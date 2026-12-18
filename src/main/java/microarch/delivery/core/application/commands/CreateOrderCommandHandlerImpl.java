package microarch.delivery.core.application.commands;

import libs.errs.Error;
import libs.errs.GeneralErrors;
import libs.errs.UnitResult;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.GeoClient;
import microarch.delivery.core.ports.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
public class CreateOrderCommandHandlerImpl implements CreateOrderCommandHandler {
    private final OrderRepository orderRepository;
    private final GeoClient geoClient;

    public CreateOrderCommandHandlerImpl(OrderRepository orderRepository, GeoClient geoClient) {
        this.orderRepository = orderRepository;
        this.geoClient = geoClient;
    }

    @Override
    @Transactional
    public UnitResult<Error> handle(CreateOrderCommand command) {
        Objects.requireNonNull(command, "command");

        if (orderRepository.findById(command.getOrderId()).isPresent())
            return UnitResult.failure(GeneralErrors.alreadyExists("order", command.getOrderId()));

        var location = geoClient.getLocation(command.getAddress());
        var orderResult = Order.create(command.getOrderId(), location, command.getVolume());
        if (orderResult.isFailure())
            return UnitResult.failure(orderResult.getError());

        orderRepository.add(orderResult.getValue());
        return UnitResult.success();
    }
}
