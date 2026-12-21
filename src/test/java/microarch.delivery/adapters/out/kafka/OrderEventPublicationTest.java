package microarch.delivery.adapters.out.kafka;

import microarch.delivery.core.application.eventhandlers.OrderEventHandler;
import microarch.delivery.core.domain.model.order.events.OrderAssignedDomainEvent;
import microarch.delivery.core.domain.model.order.events.OrderCompletedDomainEvent;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import queues.order.events.OrderEventsProto.OrderAssignedIntegrationEvent;
import queues.order.events.OrderEventsProto.OrderCompletedIntegrationEvent;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringJUnitConfig({ OrderEventHandler.class, KafkaOrderEventProducer.class })
@TestPropertySource(properties = "app.kafka.order-events-topic=order.events")
class OrderEventPublicationTest {
    @Autowired
    private ApplicationEventPublisher publisher;
    @MockitoBean
    private KafkaTemplate<String, byte[]> kafka;

    @Test
    void shouldSendAssignedThenCompletedRecordsForTheSameOrder() throws Exception {
        when(kafka.send(ArgumentMatchers.<ProducerRecord<String, byte[]>>any()))
                .thenReturn(CompletableFuture.completedFuture(null));
        var id = UUID.randomUUID();
        publisher.publishEvent(new OrderAssignedDomainEvent(id));
        publisher.publishEvent(new OrderCompletedDomainEvent(id));

        ArgumentCaptor<ProducerRecord<String, byte[]>> captor = ArgumentCaptor.captor();
        verify(kafka, times(2)).send(captor.capture());
        var records = captor.getAllValues();
        assertThat(records).allSatisfy(record -> {
            assertThat(record.topic()).isEqualTo("order.events");
            assertThat(record.key()).isEqualTo(id.toString());
        });
        assertThat(records).extracting(record -> new String(record.headers().lastHeader("eventType").value(),
                StandardCharsets.UTF_8)).containsExactly("OrderAssignedIntegrationEvent", "OrderCompletedIntegrationEvent");
        assertThat(OrderAssignedIntegrationEvent.parseFrom(records.get(0).value()).getOrderId()).isEqualTo(id.toString());
        assertThat(OrderCompletedIntegrationEvent.parseFrom(records.get(1).value()).getOrderId()).isEqualTo(id.toString());
    }
}
