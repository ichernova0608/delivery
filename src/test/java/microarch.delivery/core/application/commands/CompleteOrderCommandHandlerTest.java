package microarch.delivery.core.application.commands;

import libs.ddd.DomainEventPublisher;
import libs.errs.GeneralErrors;
import microarch.delivery.core.domain.model.courier.AssignmentStatus;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.domain.model.order.OrderStatus;
import microarch.delivery.core.ports.CourierRepository;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CompleteOrderCommandHandlerTest {
    private final CourierRepository courierRepository = mock(CourierRepository.class);
    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final DomainEventPublisher publisher = mock(DomainEventPublisher.class);
    private final CompleteOrderCommandHandlerImpl handler = new CompleteOrderCommandHandlerImpl(courierRepository,
            orderRepository, publisher);

    @Test
    void shouldCompleteAssignmentAndOrderAndSaveBothAggregates() {
        var order = assignedOrder(Location.mustCreate(5, 5));
        var courier = assignedCourier(order, Location.mustCreate(5, 5));
        var command = CompleteOrderCommand.create(courier.getId(), order.getId()).getValueOrThrow();
        when(courierRepository.findById(courier.getId())).thenReturn(Optional.of(courier));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        var result = handler.handle(command);

        assertThat(result.isSuccess()).isTrue();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(courier.getAssignments()).singleElement().extracting(assignment -> assignment.getStatus())
                .isEqualTo(AssignmentStatus.COMPLETED);
        verify(courierRepository).update(courier);
        verify(orderRepository).update(order);
        verify(publisher).publish(List.of(order));
    }

    @Test
    void shouldReturnNotFoundWhenCourierDoesNotExist() {
        var courierId = UUID.randomUUID();
        var orderId = UUID.randomUUID();
        var command = CompleteOrderCommand.create(courierId, orderId).getValueOrThrow();
        when(courierRepository.findById(courierId)).thenReturn(Optional.empty());

        var result = handler.handle(command);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(GeneralErrors.notFound("courier", courierId));
        verify(orderRepository, never()).findById(orderId);
    }

    @Test
    void shouldNotChangeAggregatesWhenCourierIsTooFarFromOrder() {
        var order = assignedOrder(Location.mustCreate(5, 5));
        var courier = assignedCourier(order, Location.mustCreate(1, 1));
        var command = CompleteOrderCommand.create(courier.getId(), order.getId()).getValueOrThrow();
        when(courierRepository.findById(courier.getId())).thenReturn(Optional.of(courier));
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));

        var result = handler.handle(command);

        assertThat(result.isFailure()).isTrue();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.ASSIGNED);
        assertThat(courier.getAssignments()).singleElement().extracting(assignment -> assignment.getStatus())
                .isEqualTo(AssignmentStatus.ASSIGNED);
        verify(courierRepository, never()).update(courier);
        verifyNoInteractions(publisher);
        verify(orderRepository, never()).update(order);
    }

    private static Order assignedOrder(Location location) {
        var order = Order.mustCreate(UUID.randomUUID(), location, Volume.mustCreate(5));
        order.assign();
        return order;
    }

    private static Courier assignedCourier(Order order, Location location) {
        var courier = Courier.mustCreate("Alex", location);
        courier.takeOrder(order);
        return courier;
    }
}
