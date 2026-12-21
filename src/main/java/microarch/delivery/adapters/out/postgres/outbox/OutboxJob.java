package microarch.delivery.adapters.out.postgres.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import libs.ddd.DomainEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import microarch.delivery.core.domain.model.order.events.OrderAssignedDomainEvent;
import microarch.delivery.core.domain.model.order.events.OrderCompletedDomainEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Slf4j
@RequiredArgsConstructor
public class OutboxJob {
    private final OutboxJpaRepository repository;
    private final ObjectMapper mapper;
    private final ApplicationEventPublisher publisher;

    @Scheduled(fixedDelayString = "${app.outbox.poll-delay-ms:1000}", initialDelayString = "${app.outbox.poll-delay-ms:1000}")
    @Transactional
    public void run() {
        for (var message : repository.lockPending()) {
            try {
                Class<? extends DomainEvent> type = switch (message.getEventType()) {
                case "OrderAssignedDomainEvent" -> OrderAssignedDomainEvent.class;
                case "OrderCompletedDomainEvent" -> OrderCompletedDomainEvent.class;
                default -> throw new IllegalArgumentException("Unknown order event: " + message.getEventType());
                };
                publisher.publishEvent(mapper.readValue(message.getPayload(), type));
                message.markProcessed();
            } catch (JsonProcessingException | RuntimeException e) {
                log.error("Failed to deliver outbox event {}", message.getEventId(), e);
            }
        }
    }
}
