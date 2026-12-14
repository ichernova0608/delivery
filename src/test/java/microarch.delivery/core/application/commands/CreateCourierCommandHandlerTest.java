package microarch.delivery.core.application.commands;

import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.ports.CourierRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class CreateCourierCommandHandlerTest {
    private final CourierRepository courierRepository = mock(CourierRepository.class);
    private final CreateCourierCommandHandlerImpl handler = new CreateCourierCommandHandlerImpl(courierRepository);

    @Test
    void shouldCreateCourierAtInitialLocationAndSaveIt() {
        var command = CreateCourierCommand.create("Alex").getValueOrThrow();

        var result = handler.handle(command);

        var captor = ArgumentCaptor.forClass(Courier.class);
        verify(courierRepository).add(captor.capture());
        var courier = captor.getValue();
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getValue()).isEqualTo(courier.getId());
        assertThat(courier.getName()).isEqualTo("Alex");
        assertThat(courier.getLocation()).isEqualTo(Location.mustCreate(1, 1));
    }

    @Test
    void shouldRejectCommandWithoutName() {
        var result = CreateCourierCommand.create(" ");

        assertThat(result.isFailure()).isTrue();
    }
}
