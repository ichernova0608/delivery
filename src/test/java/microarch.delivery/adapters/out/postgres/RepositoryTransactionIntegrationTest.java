package microarch.delivery.adapters.out.postgres;

import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class RepositoryTransactionIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private CourierRepository courierRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void shouldRollbackChangesOfDifferentAggregatesTogether() {
        var order = Order.mustCreate(UUID.randomUUID(), Location.mustCreate(5, 5), Volume.mustCreate(5));
        var courier = Courier.mustCreate("Alex", Location.mustCreate(5, 6));
        var transaction = new TransactionTemplate(transactionManager);

        transaction.executeWithoutResult(status -> {
            orderRepository.add(order);
            courierRepository.add(courier);
            status.setRollbackOnly();
        });

        assertThat(orderRepository.findById(order.getId())).isEmpty();
        assertThat(courierRepository.findById(courier.getId())).isEmpty();
    }
}
