package microarch.delivery.core.domain.model.order;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import libs.ddd.Aggregate;
import libs.errs.Error;
import libs.errs.Guard;
import libs.errs.Result;
import libs.errs.UnitResult;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import microarch.delivery.core.domain.model.order.events.OrderAssignedDomainEvent;
import microarch.delivery.core.domain.model.order.events.OrderCompletedDomainEvent;

import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "orders")
@Getter
@NoArgsConstructor(force = true, access = AccessLevel.PROTECTED)
public final class Order extends Aggregate<UUID> {

    @Embedded
    private final Location location;

    @Embedded
    private final Volume volume;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private OrderStatus status;

    private Order(UUID id, Location location, Volume volume) {
        super(id);
        this.location = location;
        this.volume = volume;
        this.status = OrderStatus.CREATED;
    }

    public static Result<Order, Error> create(UUID id, Location location, Volume volume) {
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(volume, "volume");

        var err = Guard.againstNullOrEmpty(id, "id");
        if (err != null)
            return Result.failure(err);

        return Result.success(new Order(id, location, volume));
    }

    public static Order mustCreate(UUID id, Location location, Volume volume) {
        return create(id, location, volume).getValueOrThrow();
    }

    public UnitResult<Error> assign() {
        if (status != OrderStatus.CREATED)
            return UnitResult.failure(Errors.cannotAssign());

        status = OrderStatus.ASSIGNED;
        raiseDomainEvent(new OrderAssignedDomainEvent(getId()));
        return UnitResult.success();
    }

    public UnitResult<Error> complete() {
        if (status != OrderStatus.ASSIGNED)
            return UnitResult.failure(Errors.cannotComplete());

        status = OrderStatus.COMPLETED;
        raiseDomainEvent(new OrderCompletedDomainEvent(getId()));
        return UnitResult.success();
    }

    public static final class Errors {
        private Errors() {
        }

        public static Error cannotAssign() {
            return Error.of("order.cannot.assign", "Only a created order can be assigned");
        }

        public static Error cannotComplete() {
            return Error.of("order.cannot.complete", "Only an assigned order can be completed");
        }
    }
}
