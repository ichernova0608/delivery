package microarch.delivery.core.domain.model.courier;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import libs.ddd.Aggregate;
import libs.errs.Error;
import libs.errs.GeneralErrors;
import libs.errs.Guard;
import libs.errs.Result;
import libs.errs.UnitResult;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import microarch.delivery.core.domain.model.order.Order;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;

@Entity
@Table(name = "couriers")
@Getter
@NoArgsConstructor(force = true, access = AccessLevel.PROTECTED)
public final class Courier extends Aggregate<UUID> {
    private static final int MAX_VOLUME = 20;
    private static final int MAX_MOVE_DISTANCE = 1;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "courier_id", nullable = false)
    private final List<Assignment> assignments = new ArrayList<>();

    @Column(name = "name", nullable = false)
    private final String name;

    @Embedded
    private Location location;

    @Embedded
    @AttributeOverride(name = "value", column = @Column(name = "max_volume", nullable = false))
    private final Volume maxVolume;

    private Courier(String name, Location location) {
        super(UUID.randomUUID());
        this.name = name;
        this.location = location;
        this.maxVolume = Volume.mustCreate(MAX_VOLUME);
    }

    public static Result<Courier, Error> create(String name, Location location) {
        Objects.requireNonNull(location, "location");

        var err = Guard.againstNullOrEmpty(name, "name");
        if (err != null)
            return Result.failure(err);

        return Result.success(new Courier(name, location));
    }

    public static Courier mustCreate(String name, Location location) {
        return create(name, location).getValueOrThrow();
    }

    public List<Assignment> getAssignments() {
        return List.copyOf(assignments);
    }

    public Result<Boolean, Error> canTakeOrder(Order order) {
        Objects.requireNonNull(order, "order");

        return Result.success(validateTakeOrder(order) == null);
    }

    public UnitResult<Error> takeOrder(Order order) {
        Objects.requireNonNull(order, "order");

        var error = validateTakeOrder(order);
        if (error != null)
            return UnitResult.failure(error);

        var assignmentResult = Assignment.create(order.getId(), order.getVolume(), order.getLocation());
        if (assignmentResult.isFailure())
            return UnitResult.failure(assignmentResult.getError());

        assignments.add(assignmentResult.getValue());
        return UnitResult.success();
    }

    public UnitResult<Error> completeOrder(Order order) {
        Objects.requireNonNull(order, "order");

        var assignment = findAssignment(order.getId());
        if (assignment == null)
            return UnitResult.failure(GeneralErrors.notFound("assignment", order.getId()));

        return assignment.complete(location);
    }

    public UnitResult<Error> move(Location target) {
        Objects.requireNonNull(target, "target");

        if (location.distanceTo(target) > MAX_MOVE_DISTANCE)
            return UnitResult.failure(Errors.cannotMoveFurtherThanOneStep());

        location = target;
        return UnitResult.success();
    }

    private Assignment findAssignment(UUID orderId) {
        return assignments.stream().filter(assignment -> assignment.getOrderId().equals(orderId)).findFirst()
                .orElse(null);
    }

    private Error validateTakeOrder(Order order) {
        if (findAssignment(order.getId()) != null)
            return Errors.orderAlreadyTaken();

        var volumes = Stream
                .concat(assignments.stream().filter(assignment -> assignment.getStatus() == AssignmentStatus.ASSIGNED)
                        .map(Assignment::getVolume), Stream.of(order.getVolume()))
                .toList();
        if (!maxVolume.canFit(volumes))
            return Errors.notEnoughCapacity();

        return null;
    }

    public static final class Errors {
        private Errors() {
        }

        public static Error orderAlreadyTaken() {
            return Error.of("courier.order.already.taken", "Courier has already taken this order");
        }

        public static Error notEnoughCapacity() {
            return Error.of("courier.not.enough.capacity", "Order volume exceeds courier capacity");
        }

        public static Error cannotMoveFurtherThanOneStep() {
            return Error.of("courier.cannot.move.further.than.one.step", "Courier cannot move further than one step");
        }
    }
}
