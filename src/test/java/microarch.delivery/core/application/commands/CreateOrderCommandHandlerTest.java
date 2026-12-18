package microarch.delivery.core.application.commands;

import libs.errs.GeneralErrors;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.domain.model.order.OrderStatus;
import microarch.delivery.core.ports.GeoClient;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CreateOrderCommandHandlerTest {
    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final GeoClient geoClient = mock(GeoClient.class);
    private final CreateOrderCommandHandlerImpl handler = new CreateOrderCommandHandlerImpl(orderRepository, geoClient);

    @Test
    void shouldCreateOrderAtLocationFromGeoAndSaveIt() {
        var orderId = UUID.randomUUID();
        var command = CreateOrderCommand.create(orderId, "Russia", "Moscow", "Tverskaya", "1", "10", 5)
                .getValueOrThrow();
        var location = Location.mustCreate(2, 2);
        when(orderRepository.findById(orderId)).thenReturn(Optional.empty());
        when(geoClient.getLocation(command.getAddress())).thenReturn(location);

        var result = handler.handle(command);

        var captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).add(captor.capture());
        var order = captor.getValue();
        assertThat(result.isSuccess()).isTrue();
        assertThat(order.getId()).isEqualTo(orderId);
        assertThat(order.getVolume().getValue()).isEqualTo(5);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
        assertThat(order.getLocation()).isEqualTo(location);
        verify(geoClient).getLocation(command.getAddress());
    }

    @Test
    void shouldNotRecreateExistingOrder() {
        var existingOrder = Order.mustCreate(UUID.randomUUID(), Location.mustCreate(5, 5), Volume.mustCreate(5));
        existingOrder.assign();
        existingOrder.complete();
        var command = CreateOrderCommand.create(existingOrder.getId(), "Russia", "Moscow", "Tverskaya", "1", "10", 5)
                .getValueOrThrow();
        when(orderRepository.findById(existingOrder.getId())).thenReturn(Optional.of(existingOrder));

        var result = handler.handle(command);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(GeneralErrors.alreadyExists("order", existingOrder.getId()));
        assertThat(existingOrder.getStatus()).isEqualTo(OrderStatus.COMPLETED);
        verify(orderRepository, never()).add(org.mockito.ArgumentMatchers.any());
        verifyNoInteractions(geoClient);
    }

    @Test
    void shouldRejectCommandWithInvalidAddress() {
        var result = CreateOrderCommand.create(UUID.randomUUID(), "", "Moscow", "Tverskaya", "1", "10", 5);

        assertThat(result.isFailure()).isTrue();
    }
}
