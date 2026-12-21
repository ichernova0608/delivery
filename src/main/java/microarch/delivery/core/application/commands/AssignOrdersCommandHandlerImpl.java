package microarch.delivery.core.application.commands;

import libs.ddd.DomainEventPublisher;
import libs.errs.Error;
import libs.errs.UnitResult;
import microarch.delivery.core.domain.services.DispatchDomainService;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
public class AssignOrdersCommandHandlerImpl implements AssignOrdersCommandHandler {
    private final OrderRepository orderRepository;
    private final CourierRepository courierRepository;
    private final DispatchDomainService dispatchDomainService;
    private final DomainEventPublisher domainEventPublisher;

    public AssignOrdersCommandHandlerImpl(OrderRepository orderRepository, CourierRepository courierRepository,
            DispatchDomainService dispatchDomainService, DomainEventPublisher domainEventPublisher) {
        this.orderRepository = orderRepository;
        this.courierRepository = courierRepository;
        this.dispatchDomainService = dispatchDomainService;
        this.domainEventPublisher = domainEventPublisher;
    }

    @Override
    @Transactional
    public UnitResult<Error> handle(AssignOrdersCommand command) {
        Objects.requireNonNull(command, "command");

        var order = orderRepository.findAnyCreated();
        if (order.isEmpty())
            return UnitResult.success();

        var dispatchResult = dispatchDomainService.dispatch(order.get(), courierRepository.findAll());
        if (dispatchResult.isFailure())
            return UnitResult.failure(dispatchResult.getError());

        orderRepository.update(order.get());
        courierRepository.update(dispatchResult.getValue());
        domainEventPublisher.publish(List.of(order.get()));
        return UnitResult.success();
    }
}
