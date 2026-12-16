package microarch.delivery.core.domain.services;

import microarch.delivery.core.domain.model.courier.AssignmentStatus;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.domain.model.order.OrderStatus;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class DispatchDomainServiceTest {
    private final DispatchDomainService service = new DispatchDomainServiceImpl();

    @Test
    void shouldDispatchOrderToNearestCourier() {
        var order = order(5, 5, 5);
        var farCourier = courier("Alex", 1, 1);
        var nearestCourier = courier("Bob", 5, 6);
        var otherCourier = courier("Chris", 10, 10);

        var result = service.dispatch(order, List.of(farCourier, nearestCourier, otherCourier));

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getValue()).isEqualTo(nearestCourier);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.ASSIGNED);
        assertThat(nearestCourier.getAssignments()).hasSize(1);
        var assignment = nearestCourier.getAssignments().getFirst();
        assertThat(assignment.getOrderId()).isEqualTo(order.getId());
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.ASSIGNED);
        assertThat(farCourier.getAssignments()).isEmpty();
        assertThat(otherCourier.getAssignments()).isEmpty();
    }

    @Test
    void shouldSkipNearestCourierWithoutEnoughCapacity() {
        var order = order(5, 5, 5);
        var fullCourier = courier("Alex", 5, 5);
        fullCourier.takeOrder(order(20, 1, 1));
        var availableCourier = courier("Bob", 10, 10);

        var result = service.dispatch(order, List.of(fullCourier, availableCourier));

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getValue()).isEqualTo(availableCourier);
        assertThat(fullCourier.getAssignments()).hasSize(1);
        assertThat(availableCourier.getAssignments()).hasSize(1);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.ASSIGNED);
    }

    @Test
    void shouldConsiderCourierWithExactlyEnoughCapacity() {
        var order = order(5, 5, 5);
        var courier = courier("Alex", 4, 5);
        courier.takeOrder(order(15, 1, 1));

        var result = service.dispatch(order, List.of(courier));

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getValue()).isEqualTo(courier);
        assertThat(courier.getAssignments()).hasSize(2);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.ASSIGNED);
    }

    @Test
    void shouldReturnErrorWhenAllCouriersAreFull() {
        var order = order(5, 5, 5);
        var firstCourier = courier("Alex", 5, 5);
        firstCourier.takeOrder(order(16, 1, 1));
        var secondCourier = courier("Bob", 5, 6);
        secondCourier.takeOrder(order(20, 2, 2));

        var result = service.dispatch(order, List.of(firstCourier, secondCourier));

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(DispatchDomainServiceImpl.Errors.noAvailableCouriers());
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
        assertThat(firstCourier.getAssignments()).hasSize(1);
        assertThat(secondCourier.getAssignments()).hasSize(1);
    }

    @Test
    void shouldReturnErrorWhenCourierListIsEmpty() {
        var order = order(5, 5, 5);

        var result = service.dispatch(order, List.of());

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(DispatchDomainServiceImpl.Errors.noAvailableCouriers());
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
    }

    @Test
    void shouldReturnErrorWhenOrderIsLargerThanEveryCourierCapacity() {
        var order = order(21, 5, 5);
        var courier = courier("Alex", 5, 5);

        var result = service.dispatch(order, List.of(courier));

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(DispatchDomainServiceImpl.Errors.noAvailableCouriers());
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
        assertThat(courier.getAssignments()).isEmpty();
    }

    @Test
    void shouldNotDispatchAssignedOrder() {
        var order = order(5, 5, 5);
        order.assign();
        var courier = courier("Alex", 5, 5);

        var result = service.dispatch(order, List.of(courier));

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(Order.Errors.cannotAssign());
        assertThat(order.getStatus()).isEqualTo(OrderStatus.ASSIGNED);
        assertThat(courier.getAssignments()).isEmpty();
    }

    @Test
    void shouldNotDispatchCompletedOrder() {
        var order = order(5, 5, 5);
        order.assign();
        order.complete();
        var courier = courier("Alex", 5, 5);

        var result = service.dispatch(order, List.of(courier));

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(Order.Errors.cannotAssign());
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(courier.getAssignments()).isEmpty();
    }

    @Test
    void shouldNotDispatchWhenCourierHasAlreadyTakenOrder() {
        var order = order(5, 5, 5);
        var courier = courier("Alex", 5, 5);
        courier.takeOrder(order);

        var result = service.dispatch(order, List.of(courier));

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(DispatchDomainServiceImpl.Errors.noAvailableCouriers());
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
        assertThat(courier.getAssignments()).hasSize(1);
    }

    @Test
    void shouldRejectNullOrder() {
        assertThatNullPointerException().isThrownBy(() -> service.dispatch(null, List.of())).withMessage("order");
    }

    @Test
    void shouldRejectNullCourierList() {
        assertThatNullPointerException().isThrownBy(() -> service.dispatch(order(5, 5, 5), null))
                .withMessage("couriers");
    }

    @Test
    void shouldBeRegisteredInDependencyInjectionContainer() {
        try (var context = new AnnotationConfigApplicationContext(DispatchDomainServiceImpl.class)) {
            assertThat(context.getBean(DispatchDomainService.class)).isInstanceOf(DispatchDomainServiceImpl.class);
        }
    }

    private static Courier courier(String name, int x, int y) {
        return Courier.mustCreate(name, Location.mustCreate(x, y));
    }

    private static Order order(int volume, int x, int y) {
        return Order.mustCreate(UUID.randomUUID(), Location.mustCreate(x, y), Volume.mustCreate(volume));
    }
}
