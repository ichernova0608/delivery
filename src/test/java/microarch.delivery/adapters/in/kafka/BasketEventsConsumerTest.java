package microarch.delivery.adapters.in.kafka;

import libs.errs.UnitResult;
import microarch.delivery.core.application.commands.CreateOrderCommand;
import microarch.delivery.core.application.commands.CreateOrderCommandHandler;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import queues.basket.events.BasketEventsProto;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BasketEventsConsumerTest {
    private final CreateOrderCommandHandler handler = mock(CreateOrderCommandHandler.class);
    private final BasketEventsConsumer consumer = new BasketEventsConsumer(handler);

    @Test
    void shouldCreateOrderWhenBasketIsConfirmed() {
        var basketId = UUID.randomUUID();
        var address = BasketEventsProto.Address.newBuilder().setCountry("Russia").setCity("Moscow")
                .setStreet("Айтишная").setHouse("1").setApartment("2").build();
        var event = BasketEventsProto.BasketConfirmedIntegrationEvent.newBuilder().setBasketId(basketId.toString())
                .setAddress(address).setVolume(5).build();
        when(handler.handle(any())).thenReturn(UnitResult.success());

        consumer.listen(event.toByteArray());

        var commandCaptor = ArgumentCaptor.forClass(CreateOrderCommand.class);
        verify(handler).handle(commandCaptor.capture());
        var command = commandCaptor.getValue();
        assertThat(command.getOrderId()).isEqualTo(basketId);
        assertThat(command.getAddress().getCountry()).isEqualTo("Russia");
        assertThat(command.getAddress().getCity()).isEqualTo("Moscow");
        assertThat(command.getAddress().getStreet()).isEqualTo("Айтишная");
        assertThat(command.getAddress().getHouse()).isEqualTo("1");
        assertThat(command.getAddress().getApartment()).isEqualTo("2");
        assertThat(command.getVolume().getValue()).isEqualTo(5);
    }
}
