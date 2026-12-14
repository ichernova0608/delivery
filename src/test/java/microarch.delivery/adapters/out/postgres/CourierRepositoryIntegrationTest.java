package microarch.delivery.adapters.out.postgres;

import jakarta.persistence.EntityManager;
import microarch.delivery.core.domain.model.courier.AssignmentStatus;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.CourierRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class CourierRepositoryIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    private CourierRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldAddAndRestoreCourierWithAssignments() {
        var courier = Courier.mustCreate("Alex", Location.mustCreate(5, 5));
        var order = order(Location.mustCreate(5, 6));
        courier.takeOrder(order);

        repository.add(courier);
        flushAndClear();
        var restored = repository.findById(courier.getId());

        assertThat(restored).isPresent();
        assertThat(restored.get().getName()).isEqualTo("Alex");
        assertThat(restored.get().getLocation()).isEqualTo(Location.mustCreate(5, 5));
        assertThat(restored.get().getMaxVolume()).isEqualTo(Volume.mustCreate(20));
        assertThat(restored.get().getAssignments()).hasSize(1);
        var assignment = restored.get().getAssignments().getFirst();
        assertThat(assignment.getOrderId()).isEqualTo(order.getId());
        assertThat(assignment.getVolume()).isEqualTo(order.getVolume());
        assertThat(assignment.getLocation()).isEqualTo(order.getLocation());
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.ASSIGNED);
    }

    @Test
    void shouldUpdateAndRestoreCourierWithAssignments() {
        var courier = Courier.mustCreate("Alex", Location.mustCreate(5, 5));
        var order = order(Location.mustCreate(5, 6));
        courier.takeOrder(order);
        repository.add(courier);
        flushAndClear();
        var restored = repository.findById(courier.getId()).orElseThrow();
        restored.move(Location.mustCreate(5, 6));
        restored.completeOrder(order);

        repository.update(restored);
        flushAndClear();
        var updated = repository.findById(courier.getId());

        assertThat(updated).isPresent();
        assertThat(updated.get().getLocation()).isEqualTo(Location.mustCreate(5, 6));
        assertThat(updated.get().getAssignments().getFirst().getStatus()).isEqualTo(AssignmentStatus.COMPLETED);
    }

    @Test
    void shouldFindAllCouriers() {
        var first = Courier.mustCreate("Alex", Location.mustCreate(1, 1));
        var second = Courier.mustCreate("Bob", Location.mustCreate(2, 2));
        repository.add(first);
        repository.add(second);
        flushAndClear();

        var result = repository.findAll();

        assertThat(result).extracting(Courier::getId).containsExactlyInAnyOrder(first.getId(), second.getId());
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private static Order order(Location location) {
        return Order.mustCreate(UUID.randomUUID(), location, Volume.mustCreate(5));
    }
}
