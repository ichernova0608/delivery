package microarch.delivery.core.application.commands;

import libs.errs.GeneralErrors;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.ports.CourierRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MoveCourierCommandHandlerTest {
    private final CourierRepository courierRepository = mock(CourierRepository.class);
    private final MoveCourierCommandHandlerImpl handler = new MoveCourierCommandHandlerImpl(courierRepository);

    @Test
    void shouldMoveCourierAndSaveIt() {
        var courier = Courier.mustCreate("Alex", Location.mustCreate(1, 1));
        var target = Location.mustCreate(1, 2);
        var command = MoveCourierCommand.create(courier.getId(), target).getValueOrThrow();
        when(courierRepository.findById(courier.getId())).thenReturn(Optional.of(courier));

        var result = handler.handle(command);

        assertThat(result.isSuccess()).isTrue();
        assertThat(courier.getLocation()).isEqualTo(target);
        verify(courierRepository).update(courier);
    }

    @Test
    void shouldReturnNotFoundWhenCourierDoesNotExist() {
        var courierId = UUID.randomUUID();
        var command = MoveCourierCommand.create(courierId, Location.mustCreate(1, 2)).getValueOrThrow();
        when(courierRepository.findById(courierId)).thenReturn(Optional.empty());

        var result = handler.handle(command);

        assertThat(result.isFailure()).isTrue();
        assertThat(result.getError()).isEqualTo(GeneralErrors.notFound("courier", courierId));
        verify(courierRepository, never()).update(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void shouldNotSaveCourierWhenMoveIsTooFar() {
        var courier = Courier.mustCreate("Alex", Location.mustCreate(1, 1));
        var command = MoveCourierCommand.create(courier.getId(), Location.mustCreate(3, 1)).getValueOrThrow();
        when(courierRepository.findById(courier.getId())).thenReturn(Optional.of(courier));

        var result = handler.handle(command);

        assertThat(result.isFailure()).isTrue();
        assertThat(courier.getLocation()).isEqualTo(Location.mustCreate(1, 1));
        verify(courierRepository, never()).update(org.mockito.ArgumentMatchers.any());
    }
}
