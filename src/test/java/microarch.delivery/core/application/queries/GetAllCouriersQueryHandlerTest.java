package microarch.delivery.core.application.queries;

import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.ports.CourierRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GetAllCouriersQueryHandlerTest {
    private final CourierRepository courierRepository = mock(CourierRepository.class);
    private final GetAllCouriersQueryHandlerImpl handler = new GetAllCouriersQueryHandlerImpl(courierRepository);

    @Test
    void shouldReturnAllCouriersAsDtos() {
        var first = Courier.mustCreate("Alex", Location.mustCreate(1, 2));
        var second = Courier.mustCreate("Bob", Location.mustCreate(3, 4));
        when(courierRepository.findAll()).thenReturn(List.of(first, second));

        var result = handler.handle(new GetAllCouriersQuery());

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getValue().couriers()).hasSize(2);
        assertThat(result.getValue().couriers()).anySatisfy(courier -> {
            assertThat(courier.id()).isEqualTo(first.getId());
            assertThat(courier.name()).isEqualTo("Alex");
            assertThat(courier.location().x()).isEqualTo(1);
            assertThat(courier.location().y()).isEqualTo(2);
        });
    }

    @Test
    void shouldReturnEmptyListWhenThereAreNoCouriers() {
        when(courierRepository.findAll()).thenReturn(List.of());

        var result = handler.handle(new GetAllCouriersQuery());

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getValue().couriers()).isEmpty();
    }
}
