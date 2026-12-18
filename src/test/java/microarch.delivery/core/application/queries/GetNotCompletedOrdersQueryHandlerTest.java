package microarch.delivery.core.application.queries;

import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.domain.model.kernel.Volume;
import microarch.delivery.core.domain.model.order.Order;
import microarch.delivery.core.ports.OrderRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GetNotCompletedOrdersQueryHandlerTest {
    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final GetNotCompletedOrdersQueryHandlerImpl handler = new GetNotCompletedOrdersQueryHandlerImpl(
            orderRepository);

    @Test
    void shouldReturnNotCompletedOrdersAsDtos() {
        var created = order(Location.mustCreate(1, 2));
        var assigned = order(Location.mustCreate(3, 4));
        assigned.assign();
        when(orderRepository.findAllNotCompleted()).thenReturn(List.of(created, assigned));

        var result = handler.handle(new GetNotCompletedOrdersQuery());

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getValue().orders()).hasSize(2);
        assertThat(result.getValue().orders()).anySatisfy(order -> {
            assertThat(order.id()).isEqualTo(created.getId());
            assertThat(order.location().x()).isEqualTo(1);
            assertThat(order.location().y()).isEqualTo(2);
        });
    }

    @Test
    void shouldReturnEmptyListWhenThereAreNoOrders() {
        when(orderRepository.findAllNotCompleted()).thenReturn(List.of());

        var result = handler.handle(new GetNotCompletedOrdersQuery());

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getValue().orders()).isEmpty();
    }

    private static Order order(Location location) {
        return Order.mustCreate(UUID.randomUUID(), location, Volume.mustCreate(5));
    }
}
