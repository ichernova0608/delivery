package microarch.delivery.adapters.in.http;

import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.core.application.queries.GetAllCouriersQuery;
import microarch.delivery.core.application.queries.GetAllCouriersQueryHandler;
import microarch.delivery.core.application.queries.GetAllCouriersResponse;
import microarch.delivery.core.application.queries.dto.CourierDto;
import microarch.delivery.core.application.queries.dto.LocationDto;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GetCouriersControllerTest {
    private final GetAllCouriersQueryHandler handler = mock(GetAllCouriersQueryHandler.class);
    private final GetCouriersController controller = new GetCouriersController(handler);

    @Test
    void shouldGetCouriersUsingUseCase() {
        var courierId = UUID.randomUUID();
        var responseModel = new GetAllCouriersResponse(
                List.of(new CourierDto(courierId, "Ivan", new LocationDto(3, 4))));
        when(handler.handle(any())).thenReturn(Result.success(responseModel));

        var response = controller.getCouriers();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(1);
        assertThat(response.getBody().getFirst().getId()).isEqualTo(courierId);
        assertThat(response.getBody().getFirst().getName()).isEqualTo("Ivan");
        assertThat(response.getBody().getFirst().getLocation().getX()).isEqualTo(3);
        assertThat(response.getBody().getFirst().getLocation().getY()).isEqualTo(4);
        verify(handler).handle(any(GetAllCouriersQuery.class));
    }

    @Test
    void shouldReturnInternalServerErrorWhenUseCaseFails() {
        when(handler.handle(any())).thenReturn(Result.failure(Error.of("query.error", "Unable to load couriers")));

        var response = controller.getCouriers();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
