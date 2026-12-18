package microarch.delivery.adapters.in.http;

import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.core.application.queries.GetNotCompletedOrdersQuery;
import microarch.delivery.core.application.queries.GetNotCompletedOrdersQueryHandler;
import microarch.delivery.core.application.queries.GetNotCompletedOrdersResponse;
import microarch.delivery.core.application.queries.dto.LocationDto;
import microarch.delivery.core.application.queries.dto.OrderDto;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GetOrdersControllerTest {
    private final GetNotCompletedOrdersQueryHandler handler = mock(GetNotCompletedOrdersQueryHandler.class);
    private final GetOrdersController controller = new GetOrdersController(handler);

    @Test
    void shouldGetOrdersUsingUseCase() {
        var orderId = UUID.randomUUID();
        var responseModel = new GetNotCompletedOrdersResponse(List.of(new OrderDto(orderId, new LocationDto(3, 4))));
        when(handler.handle(any())).thenReturn(Result.success(responseModel));

        var response = controller.getOrders();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(1);
        assertThat(response.getBody().getFirst().getId()).isEqualTo(orderId);
        assertThat(response.getBody().getFirst().getLocation().getX()).isEqualTo(3);
        assertThat(response.getBody().getFirst().getLocation().getY()).isEqualTo(4);
        verify(handler).handle(any(GetNotCompletedOrdersQuery.class));
    }

    @Test
    void shouldReturnInternalServerErrorWhenUseCaseFails() {
        when(handler.handle(any())).thenReturn(Result.failure(Error.of("query.error", "Unable to load orders")));

        var response = controller.getOrders();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
