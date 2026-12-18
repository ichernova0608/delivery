package microarch.delivery.adapters.out.postgres;

import jakarta.persistence.EntityManager;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.domain.model.order.OrderStatus;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class OrderRepositoryIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    private OrderRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldAddAndRestoreOrder() {
        var order = order(OrderStatus.CREATED);

        repository.add(order);
        flushAndClear();
        var restored = repository.findById(order.getId());

        assertThat(restored).isPresent();
        assertThat(restored.get().getLocation()).isEqualTo(order.getLocation());
        assertThat(restored.get().getVolume()).isEqualTo(order.getVolume());
        assertThat(restored.get().getStatus()).isEqualTo(OrderStatus.CREATED);
    }

    @Test
    void shouldUpdateAndRestoreOrder() {
        var order = order(OrderStatus.CREATED);
        repository.add(order);
        flushAndClear();
        var restored = repository.findById(order.getId()).orElseThrow();
        restored.assign();

        repository.update(restored);
        flushAndClear();
        var updated = repository.findById(order.getId());

        assertThat(updated).isPresent();
        assertThat(updated.get().getStatus()).isEqualTo(OrderStatus.ASSIGNED);
    }

    @Test
    void shouldFindAnyCreatedOrder() {
        var createdOrder = order(OrderStatus.CREATED);
        var assignedOrder = order(OrderStatus.ASSIGNED);
        repository.add(createdOrder);
        repository.add(assignedOrder);
        flushAndClear();

        var result = repository.findAnyCreated();

        assertThat(result).isPresent();
        assertThat(result.get().getStatus()).isEqualTo(OrderStatus.CREATED);
    }

    @Test
    void shouldFindAllAndOnlyAssignedOrders() {
        var firstAssigned = order(OrderStatus.ASSIGNED);
        var secondAssigned = order(OrderStatus.ASSIGNED);
        var created = order(OrderStatus.CREATED);
        var completed = order(OrderStatus.COMPLETED);
        repository.add(firstAssigned);
        repository.add(secondAssigned);
        repository.add(created);
        repository.add(completed);
        flushAndClear();

        var result = repository.findAllAssigned();

        assertThat(result).extracting(Order::getId).containsExactlyInAnyOrder(firstAssigned.getId(),
                secondAssigned.getId());
    }

    @Test
    void shouldFindAllAndOnlyNotCompletedOrders() {
        var created = order(OrderStatus.CREATED);
        var assigned = order(OrderStatus.ASSIGNED);
        var completed = order(OrderStatus.COMPLETED);
        repository.add(created);
        repository.add(assigned);
        repository.add(completed);
        flushAndClear();

        var result = repository.findAllNotCompleted();

        assertThat(result).extracting(Order::getId).containsExactlyInAnyOrder(created.getId(), assigned.getId());
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private static Order order(OrderStatus status) {
        var order = Order.mustCreate(UUID.randomUUID(), Location.mustCreate(3, 7), Volume.mustCreate(5));
        if (status == OrderStatus.ASSIGNED || status == OrderStatus.COMPLETED)
            order.assign();
        if (status == OrderStatus.COMPLETED)
            order.complete();
        return order;
    }
}
