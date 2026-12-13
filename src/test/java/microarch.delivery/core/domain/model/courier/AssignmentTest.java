package microarch.delivery.core.domain.model.courier;

import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.lang.reflect.Modifier;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class AssignmentTest {

    private static final UUID ORDER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final Volume VOLUME = Volume.mustCreate(5);
    private static final Location ORDER_LOCATION = Location.mustCreate(4, 4);

    @Test
    void derivedFromBaseEntity() {
        assertThat(Assignment.class.getSuperclass().getSimpleName()).isEqualTo("BaseEntity");
    }

    @Test
    void completionShouldOnlyBeAvailableInsideCourierAggregate() throws NoSuchMethodException {
        var completeMethod = Assignment.class.getDeclaredMethod("complete", Location.class);

        assertThat(Modifier.isPublic(completeMethod.getModifiers())).isFalse();
    }

    @Test
    void shouldCreateAssignmentWithRequiredPropertiesAndAssignedStatus() {
        var result = Assignment.create(ORDER_ID, VOLUME, ORDER_LOCATION);

        assertThat(result.isSuccess()).isTrue();
        var assignment = result.getValue();
        assertThat(assignment.getId()).isNotNull();
        assertThat(assignment.getOrderId()).isEqualTo(ORDER_ID);
        assertThat(assignment.getVolume()).isEqualTo(VOLUME);
        assertThat(assignment.getLocation()).isEqualTo(ORDER_LOCATION);
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.ASSIGNED);
    }

    @Test
    void shouldGenerateUniqueIdForEachAssignment() {
        var first = Assignment.mustCreate(UUID.randomUUID(), VOLUME, ORDER_LOCATION);
        var second = Assignment.mustCreate(UUID.randomUUID(), VOLUME, ORDER_LOCATION);

        assertThat(first.getId()).isNotEqualTo(second.getId());
        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void shouldReturnErrorWhenOrderIdIsNull() {
        var result = Assignment.create(null, VOLUME, ORDER_LOCATION);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isNotNull();
    }

    @Test
    void shouldReturnErrorWhenOrderIdIsEmpty() {
        var result = Assignment.create(new UUID(0L, 0L), VOLUME, ORDER_LOCATION);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isNotNull();
    }

    @Test
    void shouldRejectNullVolume() {
        assertThatNullPointerException().isThrownBy(() -> Assignment.create(ORDER_ID, null, ORDER_LOCATION))
                .withMessage("volume");
    }

    @Test
    void shouldRejectNullLocation() {
        assertThatNullPointerException().isThrownBy(() -> Assignment.create(ORDER_ID, VOLUME, null))
                .withMessage("location");
    }

    @ParameterizedTest
    @CsvSource({ "4, 4", "3, 4", "5, 4", "4, 3", "4, 5" })
    void shouldCompleteWhenCourierIsWithinOneStepOfOrder(int courierX, int courierY) {
        var assignment = Assignment.mustCreate(ORDER_ID, VOLUME, ORDER_LOCATION);
        var courierLocation = Location.mustCreate(courierX, courierY);

        var result = assignment.complete(courierLocation);

        assertThat(result.isSuccess()).isTrue();
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.COMPLETED);
    }

    @ParameterizedTest
    @CsvSource({ "2, 4", "3, 3" })
    void shouldNotCompleteWhenCourierIsMoreThanOneStepFromOrder(int courierX, int courierY) {
        var assignment = Assignment.mustCreate(ORDER_ID, VOLUME, ORDER_LOCATION);
        var courierLocation = Location.mustCreate(courierX, courierY);

        var result = assignment.complete(courierLocation);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(Assignment.Errors.courierTooFarFromOrder());
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.ASSIGNED);
    }

    @Test
    void shouldNotCompleteAlreadyCompletedAssignment() {
        var assignment = Assignment.mustCreate(ORDER_ID, VOLUME, ORDER_LOCATION);
        assignment.complete(ORDER_LOCATION);

        var result = assignment.complete(ORDER_LOCATION);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(Assignment.Errors.alreadyCompleted());
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.COMPLETED);
    }

    @Test
    void shouldRejectNullCourierLocation() {
        var assignment = Assignment.mustCreate(ORDER_ID, VOLUME, ORDER_LOCATION);

        assertThatNullPointerException().isThrownBy(() -> assignment.complete(null)).withMessage("courierLocation");
    }
}
