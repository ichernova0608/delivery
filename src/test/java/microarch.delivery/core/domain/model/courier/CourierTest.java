package microarch.delivery.core.domain.model.courier;

import libs.errs.GeneralErrors;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import microarch.delivery.core.domain.model.order.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CourierTest {
    private static final Location COURIER_LOCATION = Location.mustCreate(5, 5);

    @Test
    void derivedFromAggregate() {
        assertThat(Courier.class.getSuperclass().getSimpleName()).isEqualTo("Aggregate");
    }

    @Test
    void shouldCreateCourierWithRequiredPropertiesMaxVolumeAndEmptyAssignments() {
        var result = Courier.create("Alex", COURIER_LOCATION);

        assertThat(result.isSuccess()).isTrue();
        var courier = result.getValue();
        assertThat(courier.getId()).isNotNull();
        assertThat(courier.getName()).isEqualTo("Alex");
        assertThat(courier.getLocation()).isEqualTo(COURIER_LOCATION);
        assertThat(courier.getMaxVolume()).isEqualTo(Volume.mustCreate(20));
        assertThat(courier.getAssignments()).isEmpty();
    }

    @Test
    void shouldGenerateUniqueIdForEachCourier() {
        var first = Courier.mustCreate("Alex", COURIER_LOCATION);
        var second = Courier.mustCreate("Alex", COURIER_LOCATION);

        assertThat(first.getId()).isNotEqualTo(second.getId());
        assertThat(first).isNotEqualTo(second);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { " ", "   " })
    void shouldReturnErrorWhenNameIsMissing(String name) {
        var result = Courier.create(name, COURIER_LOCATION);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(GeneralErrors.valueIsRequired("name"));
    }

    @Test
    void shouldRejectNullLocation() {
        assertThatNullPointerException().isThrownBy(() -> Courier.create("Alex", null)).withMessage("location");
    }

    @Test
    void shouldNotExposeMutableAssignments() {
        var courier = Courier.mustCreate("Alex", COURIER_LOCATION);
        courier.takeOrder(order(5, COURIER_LOCATION));

        assertThatThrownBy(() -> courier.getAssignments().clear()).isInstanceOf(UnsupportedOperationException.class);
        assertThat(courier.getAssignments()).hasSize(1);
    }

    @ParameterizedTest
    @CsvSource({ "20, true", "21, false" })
    void shouldCheckWhetherFirstOrderFitsCapacity(int orderVolume, boolean expected) {
        var courier = Courier.mustCreate("Alex", COURIER_LOCATION);

        var result = courier.canTakeOrder(order(orderVolume, COURIER_LOCATION));

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getValue()).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({ "15, 5, true", "15, 6, false", "10, 10, true", "19, 2, false" })
    void shouldCheckWhetherTotalActiveVolumeFitsCapacity(int occupiedVolume, int nextVolume, boolean expected) {
        var courier = Courier.mustCreate("Alex", COURIER_LOCATION);
        courier.takeOrder(order(occupiedVolume, COURIER_LOCATION));

        var result = courier.canTakeOrder(order(nextVolume, COURIER_LOCATION));

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getValue()).isEqualTo(expected);
    }

    @Test
    void shouldReleaseCapacityWhenAssignmentIsCompleted() {
        var courier = Courier.mustCreate("Alex", COURIER_LOCATION);
        var firstOrder = order(20, COURIER_LOCATION);
        courier.takeOrder(firstOrder);
        courier.completeOrder(firstOrder);

        var result = courier.canTakeOrder(order(20, COURIER_LOCATION));

        assertThat(result.getValue()).isTrue();
    }

    @Test
    void shouldNotReportSameOrderAsAvailableTwice() {
        var courier = Courier.mustCreate("Alex", COURIER_LOCATION);
        var order = order(5, COURIER_LOCATION);
        courier.takeOrder(order);

        var result = courier.canTakeOrder(order);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getValue()).isFalse();
    }

    @Test
    void shouldRejectNullOrderWhenCheckingCapacity() {
        var courier = Courier.mustCreate("Alex", COURIER_LOCATION);

        assertThatNullPointerException().isThrownBy(() -> courier.canTakeOrder(null)).withMessage("order");
    }

    @Test
    void shouldCreateAssignmentWhenTakingOrder() {
        var courier = Courier.mustCreate("Alex", COURIER_LOCATION);
        var order = order(7, Location.mustCreate(2, 3));

        var result = courier.takeOrder(order);

        assertThat(result.isSuccess()).isTrue();
        assertThat(courier.getAssignments()).hasSize(1);
        var assignment = courier.getAssignments().getFirst();
        assertThat(assignment.getOrderId()).isEqualTo(order.getId());
        assertThat(assignment.getVolume()).isEqualTo(order.getVolume());
        assertThat(assignment.getLocation()).isEqualTo(order.getLocation());
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.ASSIGNED);
    }

    @Test
    void shouldNotTakeOrderWhenCapacityIsExceeded() {
        var courier = Courier.mustCreate("Alex", COURIER_LOCATION);
        courier.takeOrder(order(15, COURIER_LOCATION));

        var result = courier.takeOrder(order(6, COURIER_LOCATION));

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(Courier.Errors.notEnoughCapacity());
        assertThat(courier.getAssignments()).hasSize(1);
    }

    @Test
    void shouldNotTakeSameOrderTwice() {
        var courier = Courier.mustCreate("Alex", COURIER_LOCATION);
        var order = order(5, COURIER_LOCATION);
        courier.takeOrder(order);

        var result = courier.takeOrder(order);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(Courier.Errors.orderAlreadyTaken());
        assertThat(courier.getAssignments()).hasSize(1);
    }

    @Test
    void shouldRejectNullOrderWhenTakingOrder() {
        var courier = Courier.mustCreate("Alex", COURIER_LOCATION);

        assertThatNullPointerException().isThrownBy(() -> courier.takeOrder(null)).withMessage("order");
    }

    @ParameterizedTest
    @CsvSource({ "5, 5", "4, 5", "6, 5", "5, 4", "5, 6" })
    void shouldCompleteAssignmentWhenCourierIsWithinOneStep(int orderX, int orderY) {
        var courier = Courier.mustCreate("Alex", COURIER_LOCATION);
        var order = order(5, Location.mustCreate(orderX, orderY));
        courier.takeOrder(order);

        var result = courier.completeOrder(order);

        assertThat(result.isSuccess()).isTrue();
        assertThat(courier.getAssignments().getFirst().getStatus()).isEqualTo(AssignmentStatus.COMPLETED);
    }

    @ParameterizedTest
    @CsvSource({ "3, 5", "4, 4", "6, 6" })
    void shouldNotCompleteAssignmentWhenCourierIsTooFar(int orderX, int orderY) {
        var courier = Courier.mustCreate("Alex", COURIER_LOCATION);
        var order = order(5, Location.mustCreate(orderX, orderY));
        courier.takeOrder(order);

        var result = courier.completeOrder(order);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(Assignment.Errors.courierTooFarFromOrder());
        assertThat(courier.getAssignments().getFirst().getStatus()).isEqualTo(AssignmentStatus.ASSIGNED);
    }

    @Test
    void shouldNotCompleteOrderWithoutAssignment() {
        var courier = Courier.mustCreate("Alex", COURIER_LOCATION);
        var order = order(5, COURIER_LOCATION);

        var result = courier.completeOrder(order);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(GeneralErrors.notFound("assignment", order.getId()));
    }

    @Test
    void shouldNotCompleteAssignmentTwice() {
        var courier = Courier.mustCreate("Alex", COURIER_LOCATION);
        var order = order(5, COURIER_LOCATION);
        courier.takeOrder(order);
        courier.completeOrder(order);

        var result = courier.completeOrder(order);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(Assignment.Errors.alreadyCompleted());
    }

    @Test
    void shouldRejectNullOrderWhenCompletingAssignment() {
        var courier = Courier.mustCreate("Alex", COURIER_LOCATION);

        assertThatNullPointerException().isThrownBy(() -> courier.completeOrder(null)).withMessage("order");
    }

    @ParameterizedTest
    @CsvSource({ "5, 5", "4, 5", "6, 5", "5, 4", "5, 6" })
    void shouldMoveNoFurtherThanOneStep(int targetX, int targetY) {
        var courier = Courier.mustCreate("Alex", COURIER_LOCATION);
        var target = Location.mustCreate(targetX, targetY);

        var result = courier.move(target);

        assertThat(result.isSuccess()).isTrue();
        assertThat(courier.getLocation()).isEqualTo(target);
    }

    @ParameterizedTest
    @CsvSource({ "3, 5", "4, 4", "6, 6", "5, 7" })
    void shouldNotMoveFurtherThanOneStep(int targetX, int targetY) {
        var courier = Courier.mustCreate("Alex", COURIER_LOCATION);

        var result = courier.move(Location.mustCreate(targetX, targetY));

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(Courier.Errors.cannotMoveFurtherThanOneStep());
        assertThat(courier.getLocation()).isEqualTo(COURIER_LOCATION);
    }

    @Test
    void shouldRejectNullTargetLocation() {
        var courier = Courier.mustCreate("Alex", COURIER_LOCATION);

        assertThatNullPointerException().isThrownBy(() -> courier.move(null)).withMessage("target");
    }

    private static Order order(int volume, Location location) {
        return Order.mustCreate(UUID.randomUUID(), location, Volume.mustCreate(volume));
    }
}
