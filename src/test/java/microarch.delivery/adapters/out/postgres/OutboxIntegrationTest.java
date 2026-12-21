package microarch.delivery.adapters.out.postgres;

import libs.ddd.DomainEventPublisher;
import microarch.delivery.adapters.out.postgres.outbox.OutboxJob;
import microarch.delivery.adapters.out.postgres.outbox.OutboxJpaRepository;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.domain.model.order.events.OrderAssignedDomainEvent;
import microarch.delivery.core.domain.model.order.events.OrderCompletedDomainEvent;
import microarch.delivery.core.ports.OrderEventProducer;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = { "app.outbox.poll-delay-ms=3600000", "spring.quartz.auto-startup=false",
        "spring.kafka.listener.auto-startup=false" })
class OutboxIntegrationTest extends PostgresIntegrationTestBase {
    @Autowired
    private OrderRepository orders;
    @Autowired
    private DomainEventPublisher publisher;
    @Autowired
    private OutboxJpaRepository outbox;
    @Autowired
    private OutboxJob job;
    @Autowired
    private TransactionTemplate tx;
    @MockitoBean
    private OrderEventProducer producer;

    @Test
    void shouldRollBackOrderAndOutboxTogether() {
        var order = newOrder();
        long countBefore = outbox.count();
        tx.executeWithoutResult(status -> {
            order.assign();
            orders.add(order);
            publisher.publish(List.of(order));
            assertThat(outbox.count()).isEqualTo(countBefore + 1);
            status.setRollbackOnly();
        });
        assertThat(orders.findById(order.getId())).isEmpty();
        assertThat(outbox.count()).isEqualTo(countBefore);
        verifyNoInteractions(producer);
    }

    @Test
    void shouldRetryAssignmentBeforeCompletionAndNotResendProcessedRows() {
        var order = newOrder();
        order.assign();
        var assigned = order.getDomainEvents().get(0);
        tx.executeWithoutResult(s -> publisher.publish(List.of(order)));
        order.complete();
        tx.executeWithoutResult(s -> publisher.publish(List.of(order)));
        verifyNoInteractions(producer);

        doThrow(new IllegalStateException("Broker unavailable")).doNothing().when(producer)
                .produce(any(OrderAssignedDomainEvent.class));
        job.run();
        assertThat(outbox.findAll()).hasSize(2).allMatch(m -> m.getProcessedOnUtc() == null);
        job.run();
        job.run();
        job.run();

        var sent = inOrder(producer);
        var assignments = ArgumentCaptor.forClass(OrderAssignedDomainEvent.class);
        sent.verify(producer, times(2)).produce(assignments.capture());
        assertThat(assignments.getAllValues()).allSatisfy(e -> {
            assertThat(e.getOrderId()).isEqualTo(order.getId());
            assertThat(e.getEventId()).isEqualTo(assigned.getEventId());
            assertThat(e.getOccurredOnUtc()).isEqualTo(assigned.getOccurredOnUtc());
        });
        var completion = ArgumentCaptor.forClass(OrderCompletedDomainEvent.class);
        sent.verify(producer).produce(completion.capture());
        assertThat(completion.getValue().getOrderId()).isEqualTo(order.getId());
        verifyNoMoreInteractions(producer);
        assertThat(outbox.findAll()).hasSize(2).allMatch(m -> m.getProcessedOnUtc() != null);
    }

    private static Order newOrder() {
        return Order.mustCreate(UUID.randomUUID(), Location.mustCreate(2, 2), Volume.mustCreate(5));
    }
}
