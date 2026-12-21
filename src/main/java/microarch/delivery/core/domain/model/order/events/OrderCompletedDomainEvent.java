package microarch.delivery.core.domain.model.order.events;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import libs.ddd.DomainEvent;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
public final class OrderCompletedDomainEvent extends DomainEvent {
    private final UUID orderId;

    public OrderCompletedDomainEvent(UUID orderId) {
        super(orderId);
        this.orderId = orderId;
    }

    @JsonCreator
    private OrderCompletedDomainEvent(@JsonProperty("orderId") UUID orderId, @JsonProperty("eventId") UUID eventId,
            @JsonProperty("occurredOnUtc") Instant occurredOnUtc) {
        super(orderId, eventId, occurredOnUtc);
        this.orderId = orderId;
    }
}
