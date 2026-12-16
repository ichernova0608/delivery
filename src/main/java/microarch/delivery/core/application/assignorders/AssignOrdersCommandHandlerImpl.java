package microarch.delivery.core.application.assignorders;

import libs.errs.Error;
import libs.errs.UnitResult;
import microarch.delivery.core.domain.services.DispatchDomainService;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AssignOrdersCommandHandlerImpl implements AssignOrdersCommandHandler {
    private final OrderRepository orderRepository;
    private final CourierRepository courierRepository;
    private final DispatchDomainService dispatchDomainService;

    public AssignOrdersCommandHandlerImpl(OrderRepository orderRepository, CourierRepository courierRepository,
            DispatchDomainService dispatchDomainService) {
        this.orderRepository = orderRepository;
        this.courierRepository = courierRepository;
        this.dispatchDomainService = dispatchDomainService;
    }

    @Override
    @Transactional
    public UnitResult<Error> handle() {
        var order = orderRepository.findAnyCreated();
        if (order.isEmpty())
            return UnitResult.success();

        var dispatchResult = dispatchDomainService.dispatch(order.get(), courierRepository.findAll());
        if (dispatchResult.isFailure())
            return UnitResult.failure(dispatchResult.getError());

        orderRepository.update(order.get());
        courierRepository.update(dispatchResult.getValue());
        return UnitResult.success();
    }
}
