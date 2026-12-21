package microarch.delivery.core.application.eventhandlers;

import lombok.RequiredArgsConstructor;
import microarch.delivery.core.domain.model.order.events.OrderAssignedDomainEvent;
import microarch.delivery.core.domain.model.order.events.OrderCompletedDomainEvent;
import microarch.delivery.core.ports.OrderEventProducer;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OrderEventHandler {
    private final OrderEventProducer producer;

    @EventListener
    public void handle(OrderAssignedDomainEvent event) {
        producer.produce(event);
    }

    @EventListener
    public void handle(OrderCompletedDomainEvent event) {
        producer.produce(event);
    }
}
