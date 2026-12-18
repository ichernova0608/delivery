package microarch.delivery.adapters.in.http;

import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.adapters.in.http.model.NewCourier;
import microarch.delivery.core.application.commands.CreateCourierCommand;
import microarch.delivery.core.application.commands.CreateCourierCommandHandler;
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

class CreateCourierControllerTest {
    private final CreateCourierCommandHandler handler = mock(CreateCourierCommandHandler.class);
    private final CreateCourierController controller = new CreateCourierController(handler);

    @Test
    void shouldCreateCourierUsingUseCase() {
        var courierId = UUID.randomUUID();
        when(handler.handle(any())).thenReturn(Result.success(courierId));

        var response = controller.createCourier(new NewCourier("Ivan"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getCourierId()).isEqualTo(courierId);
        var command = ArgumentCaptor.forClass(CreateCourierCommand.class);
        verify(handler).handle(command.capture());
        assertThat(command.getValue().getName()).isEqualTo("Ivan");
    }

    @Test
    void shouldReturnBadRequestForInvalidCourier() {
        var response = controller.createCourier(new NewCourier(""));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        verify(handler, never()).handle(any());
    }

    @Test
    void shouldReturnConflictWhenUseCaseFails() {
        when(handler.handle(any())).thenReturn(Result.failure(Error.of("courier.error", "Unable to create courier")));

        var response = controller.createCourier(new NewCourier("Ivan"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }
}
