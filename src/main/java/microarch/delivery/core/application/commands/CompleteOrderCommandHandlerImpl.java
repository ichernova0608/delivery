package microarch.delivery.core.application.commands;

import libs.errs.Error;
import libs.errs.GeneralErrors;
import libs.errs.UnitResult;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.domain.model.order.OrderStatus;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
public class CompleteOrderCommandHandlerImpl implements CompleteOrderCommandHandler {
    private final CourierRepository courierRepository;
    private final OrderRepository orderRepository;

    public CompleteOrderCommandHandlerImpl(CourierRepository courierRepository, OrderRepository orderRepository) {
        this.courierRepository = courierRepository;
        this.orderRepository = orderRepository;
    }

    @Override
    @Transactional
    public UnitResult<Error> handle(CompleteOrderCommand command) {
        Objects.requireNonNull(command, "command");

        var courier = courierRepository.findById(command.getCourierId());
        if (courier.isEmpty())
            return UnitResult.failure(GeneralErrors.notFound("courier", command.getCourierId()));

        var order = orderRepository.findById(command.getOrderId());
        if (order.isEmpty())
            return UnitResult.failure(GeneralErrors.notFound("order", command.getOrderId()));
        if (order.get().getStatus() != OrderStatus.ASSIGNED)
            return UnitResult.failure(Order.Errors.cannotComplete());

        var completeAssignmentResult = courier.get().completeOrder(order.get());
        if (completeAssignmentResult.isFailure())
            return completeAssignmentResult;

        var completeOrderResult = order.get().complete();
        if (completeOrderResult.isFailure())
            return completeOrderResult;

        courierRepository.update(courier.get());
        orderRepository.update(order.get());
        return UnitResult.success();
    }
}
