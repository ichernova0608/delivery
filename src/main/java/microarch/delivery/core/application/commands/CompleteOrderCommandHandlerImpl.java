package microarch.delivery.core.application.commands;

import libs.errs.Error;
import libs.errs.GeneralErrors;
import libs.errs.UnitResult;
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
