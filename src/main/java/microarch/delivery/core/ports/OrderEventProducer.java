package microarch.delivery.core.ports;

import microarch.delivery.core.domain.model.order.events.OrderAssignedDomainEvent;
import microarch.delivery.core.domain.model.order.events.OrderCompletedDomainEvent;

public interface OrderEventProducer {
    void produce(OrderAssignedDomainEvent event);

    void produce(OrderCompletedDomainEvent event);
}
