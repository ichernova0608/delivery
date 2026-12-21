package microarch.delivery.core.application.commands;

import libs.ddd.DomainEventPublisher;
import libs.errs.Result;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.domain.model.order.OrderStatus;
import microarch.delivery.core.domain.services.DispatchDomainService;
import microarch.delivery.core.domain.services.DispatchDomainServiceImpl;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AssignOrdersCommandHandlerTest {
    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final CourierRepository courierRepository = mock(CourierRepository.class);
    private final DispatchDomainService dispatchDomainService = mock(DispatchDomainService.class);
    private final DomainEventPublisher publisher = mock(DomainEventPublisher.class);
    private final AssignOrdersCommandHandlerImpl handler = new AssignOrdersCommandHandlerImpl(orderRepository,
            courierRepository, dispatchDomainService, publisher);

    @Test
    void shouldAssignOrderAndSaveBothAggregates() {
        var order = order();
        var courier = courier();
        when(orderRepository.findAnyCreated()).thenReturn(Optional.of(order));
        when(courierRepository.findAll()).thenReturn(List.of(courier));
        when(dispatchDomainService.dispatch(order, List.of(courier))).thenAnswer(invocation -> {
            var result = new DispatchDomainServiceImpl().dispatch(order, List.of(courier));
            return result;
        });

        var result = handler.handle(new AssignOrdersCommand());

        assertThat(result.isSuccess()).isTrue();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.ASSIGNED);
        assertThat(courier.getAssignments()).hasSize(1);
        verify(orderRepository).update(order);
        verify(courierRepository).update(courier);
        verify(publisher).publish(List.of(order));
    }

    @Test
    void shouldDoNothingWhenThereAreNoCreatedOrders() {
        when(orderRepository.findAnyCreated()).thenReturn(Optional.empty());

        var result = handler.handle(new AssignOrdersCommand());

        assertThat(result.isSuccess()).isTrue();
        verifyNoInteractions(courierRepository, dispatchDomainService, publisher);
        verify(orderRepository, never()).update(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void shouldNotSaveAggregatesWhenDispatchFails() {
        var order = order();
        var couriers = List.of(courier());
        var error = DispatchDomainServiceImpl.Errors.noAvailableCouriers();
        when(orderRepository.findAnyCreated()).thenReturn(Optional.of(order));
        when(courierRepository.findAll()).thenReturn(couriers);
        when(dispatchDomainService.dispatch(order, couriers)).thenReturn(Result.failure(error));

        var result = handler.handle(new AssignOrdersCommand());

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(error);
        verifyNoInteractions(publisher);
        verify(orderRepository, never()).update(org.mockito.ArgumentMatchers.any());
        verify(courierRepository, never()).update(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void shouldDefineTransactionBoundary() throws NoSuchMethodException {
        var handleMethod = AssignOrdersCommandHandlerImpl.class.getMethod("handle", AssignOrdersCommand.class);

        assertThat(handleMethod.isAnnotationPresent(Transactional.class)).isTrue();
    }

    private static Order order() {
        return Order.mustCreate(UUID.randomUUID(), Location.mustCreate(5, 5), Volume.mustCreate(5));
    }

    private static Courier courier() {
        return Courier.mustCreate("Alex", Location.mustCreate(5, 6));
    }
}
