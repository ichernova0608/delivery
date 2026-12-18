package microarch.delivery.adapters.in.http;

import libs.errs.Error;
import libs.errs.UnitResult;
import microarch.delivery.adapters.in.http.model.Location;
import microarch.delivery.core.application.commands.MoveCourierCommand;
import microarch.delivery.core.application.commands.MoveCourierCommandHandler;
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

class MoveCourierControllerTest {
    private final MoveCourierCommandHandler handler = mock(MoveCourierCommandHandler.class);
    private final MoveCourierController controller = new MoveCourierController(handler);

    @Test
    void shouldMoveCourierUsingUseCase() {
        var courierId = UUID.randomUUID();
        when(handler.handle(any())).thenReturn(UnitResult.success());

        var response = controller.moveCourier(courierId, new Location(5, 6));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        var command = ArgumentCaptor.forClass(MoveCourierCommand.class);
        verify(handler).handle(command.capture());
        assertThat(command.getValue().getCourierId()).isEqualTo(courierId);
        assertThat(command.getValue().getLocation().getX()).isEqualTo(5);
        assertThat(command.getValue().getLocation().getY()).isEqualTo(6);
    }

    @Test
    void shouldReturnBadRequestForLocationOutsideDomainBounds() {
        var response = controller.moveCourier(UUID.randomUUID(), new Location(0, 11));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        verify(handler, never()).handle(any());
    }

    @Test
    void shouldReturnConflictWhenUseCaseFails() {
        when(handler.handle(any())).thenReturn(UnitResult.failure(Error.of("courier.error", "Unable to move courier")));

        var response = controller.moveCourier(UUID.randomUUID(), new Location(5, 6));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }
}
