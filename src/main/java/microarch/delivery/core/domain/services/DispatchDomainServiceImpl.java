package microarch.delivery.core.domain.services;

import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.domain.model.order.OrderStatus;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
public final class DispatchDomainServiceImpl implements DispatchDomainService {

    @Override
    public Result<Courier, Error> dispatch(Order order, List<Courier> couriers) {
        Objects.requireNonNull(order, "order");
        Objects.requireNonNull(couriers, "couriers");

        if (order.getStatus() != OrderStatus.CREATED)
            return Result.failure(Order.Errors.cannotAssign());

        var courier = couriers.stream().filter(candidate -> candidate.canTakeOrder(order).getValue())
                .min(Comparator.comparingInt(candidate -> candidate.getLocation().distanceTo(order.getLocation())))
                .orElse(null);
        if (courier == null)
            return Result.failure(Errors.noAvailableCouriers());

        var takeOrderResult = courier.takeOrder(order);
        if (takeOrderResult.isFailure())
            return Result.failure(takeOrderResult.getError());

        var assignOrderResult = order.assign();
        if (assignOrderResult.isFailure())
            return Result.failure(assignOrderResult.getError());

        return Result.success(courier);
    }

    public static final class Errors {
        private Errors() {
        }

        public static Error noAvailableCouriers() {
            return Error.of("dispatch.no.available.couriers", "There are no couriers available to take the order");
        }
    }
}
