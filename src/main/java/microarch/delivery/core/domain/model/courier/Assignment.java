package microarch.delivery.core.domain.model.courier;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import libs.ddd.BaseEntity;
import libs.errs.Error;
import libs.errs.Guard;
import libs.errs.Result;
import libs.errs.UnitResult;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;

import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "assignments")
@Getter
@NoArgsConstructor(force = true, access = AccessLevel.PROTECTED)
public final class Assignment extends BaseEntity<UUID> {
    private static final int MAX_COMPLETION_DISTANCE = 1;

    @Column(name = "order_id", nullable = false, unique = true)
    private final UUID orderId;

    @Embedded
    private final Volume volume;

    @Embedded
    private final Location location;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private AssignmentStatus status;

    private Assignment(UUID orderId, Volume volume, Location location) {
        super(UUID.randomUUID());
        this.orderId = orderId;
        this.volume = volume;
        this.location = location;
        this.status = AssignmentStatus.ASSIGNED;
    }

    public static Result<Assignment, Error> create(UUID orderId, Volume volume, Location location) {
        Objects.requireNonNull(volume, "volume");
        Objects.requireNonNull(location, "location");

        var err = Guard.againstNullOrEmpty(orderId, "orderId");
        if (err != null)
            return Result.failure(err);

        return Result.success(new Assignment(orderId, volume, location));
    }

    public static Assignment mustCreate(UUID orderId, Volume volume, Location location) {
        return create(orderId, volume, location).getValueOrThrow();
    }

    public UnitResult<Error> complete(Location courierLocation) {
        Objects.requireNonNull(courierLocation, "courierLocation");

        if (status == AssignmentStatus.COMPLETED)
            return UnitResult.failure(Errors.alreadyCompleted());

        if (location.distanceTo(courierLocation) > MAX_COMPLETION_DISTANCE)
            return UnitResult.failure(Errors.courierTooFarFromOrder());

        status = AssignmentStatus.COMPLETED;
        return UnitResult.success();
    }

    public static final class Errors {
        private Errors() {
        }

        public static Error alreadyCompleted() {
            return Error.of("assignment.already.completed", "Assignment is already completed");
        }

        public static Error courierTooFarFromOrder() {
            return Error.of("assignment.courier.too.far.from.order",
                    "Courier must be within one step of the order location");
        }
    }
}
