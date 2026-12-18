package microarch.delivery.adapters.in.http;

import libs.errs.Error;
import libs.errs.UnitResult;
import microarch.delivery.core.application.commands.CompleteOrderCommand;
import microarch.delivery.core.application.commands.CompleteOrderCommandHandler;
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

class CompleteOrderControllerTest {
    private final CompleteOrderCommandHandler handler = mock(CompleteOrderCommandHandler.class);
    private final CompleteOrderController controller = new CompleteOrderController(handler);

    @Test
    void shouldCompleteOrderUsingUseCase() {
        var courierId = UUID.randomUUID();
        var orderId = UUID.randomUUID();
        when(handler.handle(any())).thenReturn(UnitResult.success());

        var response = controller.completeOrder(courierId, orderId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        var command = ArgumentCaptor.forClass(CompleteOrderCommand.class);
        verify(handler).handle(command.capture());
        assertThat(command.getValue().getCourierId()).isEqualTo(courierId);
        assertThat(command.getValue().getOrderId()).isEqualTo(orderId);
    }

    @Test
    void shouldReturnBadRequestForInvalidIdentifiers() {
        var response = controller.completeOrder(null, UUID.randomUUID());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        verify(handler, never()).handle(any());
    }

    @Test
    void shouldReturnConflictWhenUseCaseFails() {
        when(handler.handle(any())).thenReturn(UnitResult.failure(Error.of("order.error", "Unable to complete order")));

        var response = controller.completeOrder(UUID.randomUUID(), UUID.randomUUID());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }
}
