package microarch.delivery.core.domain.model.order;

import libs.errs.GeneralErrors;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import microarch.delivery.core.domain.model.order.events.OrderAssignedDomainEvent;
import microarch.delivery.core.domain.model.order.events.OrderCompletedDomainEvent;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class OrderTest {
    private static final UUID ORDER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final Location LOCATION = Location.mustCreate(4, 7);
    private static final Volume VOLUME = Volume.mustCreate(5);

    @Test
    void derivedFromAggregate() {
        assertThat(Order.class.getSuperclass().getSimpleName()).isEqualTo("Aggregate");
    }

    @Test
    void shouldCreateOrderWithRequiredPropertiesAndCreatedStatus() {
        var result = Order.create(ORDER_ID, LOCATION, VOLUME);

        assertThat(result.isSuccess()).isTrue();
        var order = result.getValue();
        assertThat(order.getId()).isEqualTo(ORDER_ID);
        assertThat(order.getLocation()).isEqualTo(LOCATION);
        assertThat(order.getVolume()).isEqualTo(VOLUME);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
    }

    @Test
    void shouldReturnErrorWhenIdIsNull() {
        var result = Order.create(null, LOCATION, VOLUME);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(GeneralErrors.valueIsRequired("id"));
    }

    @Test
    void shouldReturnErrorWhenIdIsEmpty() {
        var result = Order.create(new UUID(0L, 0L), LOCATION, VOLUME);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(GeneralErrors.valueIsRequired("id"));
    }

    @Test
    void shouldRejectNullLocation() {
        assertThatNullPointerException().isThrownBy(() -> Order.create(ORDER_ID, null, VOLUME)).withMessage("location");
    }

    @Test
    void shouldRejectNullVolume() {
        assertThatNullPointerException().isThrownBy(() -> Order.create(ORDER_ID, LOCATION, null)).withMessage("volume");
    }

    @Test
    void shouldBeEqualWhenIdsMatch() {
        var first = Order.mustCreate(ORDER_ID, LOCATION, VOLUME);
        var second = Order.mustCreate(ORDER_ID, Location.mustCreate(1, 1), Volume.mustCreate(10));

        assertThat(first).isEqualTo(second);
        assertThat(first.hashCode()).isEqualTo(second.hashCode());
    }

    @Test
    void shouldAssignCreatedOrder() {
        var order = Order.mustCreate(ORDER_ID, LOCATION, VOLUME);

        var result = order.assign();

        assertThat(result.isSuccess()).isTrue();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.ASSIGNED);
    }

    @Test
    void shouldNotAssignAlreadyAssignedOrder() {
        var order = Order.mustCreate(ORDER_ID, LOCATION, VOLUME);
        order.assign();

        var result = order.assign();

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(Order.Errors.cannotAssign());
        assertThat(order.getStatus()).isEqualTo(OrderStatus.ASSIGNED);
    }

    @Test
    void shouldNotAssignCompletedOrder() {
        var order = completedOrder();

        var result = order.assign();

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(Order.Errors.cannotAssign());
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
    }

    @Test
    void shouldCompleteAssignedOrder() {
        var order = Order.mustCreate(ORDER_ID, LOCATION, VOLUME);
        order.assign();

        var result = order.complete();

        assertThat(result.isSuccess()).isTrue();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
    }

    @Test
    void shouldNotCompleteCreatedOrder() {
        var order = Order.mustCreate(ORDER_ID, LOCATION, VOLUME);

        var result = order.complete();

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(Order.Errors.cannotComplete());
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
    }

    @Test
    void shouldNotCompleteAlreadyCompletedOrder() {
        var order = completedOrder();

        var result = order.complete();

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(Order.Errors.cannotComplete());
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
    }

    private static Order completedOrder() {
        var order = Order.mustCreate(ORDER_ID, LOCATION, VOLUME);
        order.assign();
        order.complete();
        return order;
    }

    @Test
    void shouldRaiseEventsOnlyForSuccessfulTransitions() {
        var order = Order.mustCreate(ORDER_ID, LOCATION, VOLUME);
        order.complete();
        assertThat(order.getDomainEvents()).isEmpty();
        order.assign();
        order.assign();
        order.complete();
        order.complete();
        assertThat(order.getDomainEvents()).satisfiesExactly(
                e -> assertThat(e).isInstanceOfSatisfying(OrderAssignedDomainEvent.class,
                        assigned -> assertThat(assigned.getOrderId()).isEqualTo(ORDER_ID)),
                e -> assertThat(e).isInstanceOfSatisfying(OrderCompletedDomainEvent.class,
                        completed -> assertThat(completed.getOrderId()).isEqualTo(ORDER_ID)));
    }
}
