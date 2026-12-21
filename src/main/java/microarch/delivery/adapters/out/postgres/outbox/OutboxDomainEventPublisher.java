package microarch.delivery.adapters.out.postgres.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import libs.ddd.Aggregate;
import libs.ddd.DomainEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class OutboxDomainEventPublisher implements DomainEventPublisher {
    private final OutboxJpaRepository repository;
    private final ObjectMapper mapper;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void publish(Iterable<? extends Aggregate<?>> aggregates) {
        for (var aggregate : aggregates) {
            for (var event : aggregate.getDomainEvents()) {
                try {
                    repository.save(
                            new OutboxMessage(aggregate.getId().toString(), event, mapper.writeValueAsString(event)));
                } catch (JsonProcessingException e) {
                    throw new IllegalStateException("Cannot serialize outbox event " + event.getEventId(), e);
                }
            }
            aggregate.clearDomainEvents();
        }
    }
}
