package microarch.delivery.adapters.in.http;

import libs.errs.Error;
import libs.errs.UnitResult;
import microarch.delivery.adapters.in.http.model.Address;
import microarch.delivery.adapters.in.http.model.NewOrder;
import microarch.delivery.core.application.commands.CreateOrderCommand;
import microarch.delivery.core.application.commands.CreateOrderCommandHandler;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CreateOrderControllerTest {
    private final CreateOrderCommandHandler handler = mock(CreateOrderCommandHandler.class);
    private final CreateOrderController controller = new CreateOrderController(handler);

    @Test
    void shouldCreateOrderUsingUseCase() {
        var orderId = UUID.randomUUID();
        var address = new Address("Russia", "Moscow", "Tverskaya", "1", "2");
        var request = new NewOrder(orderId, address, 5);
        when(handler.handle(any())).thenReturn(UnitResult.success());

        var response = controller.createOrder(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getOrderId()).isEqualTo(orderId);
        var command = ArgumentCaptor.forClass(CreateOrderCommand.class);
        verify(handler).handle(command.capture());
        assertThat(command.getValue().getOrderId()).isEqualTo(orderId);
        assertThat(command.getValue().getVolume().getValue()).isEqualTo(5);
    }

    @Test
    void shouldReturnBadRequestForInvalidOrder() {
        var address = new Address("Russia", "Moscow", "Tverskaya", "1", "2");

        var response = controller.createOrder(new NewOrder(UUID.randomUUID(), address, 0));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        verify(handler, never()).handle(any());
    }

    @Test
    void shouldReturnConflictWhenUseCaseFails() {
        var request = new NewOrder(UUID.randomUUID(), new Address("Russia", "Moscow", "Tverskaya", "1", "2"), 5);
        when(handler.handle(any())).thenReturn(UnitResult.failure(Error.of("order.exists", "Order exists")));

        var response = controller.createOrder(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }
}
