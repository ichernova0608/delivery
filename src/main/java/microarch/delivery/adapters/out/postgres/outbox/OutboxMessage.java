package microarch.delivery.adapters.out.postgres.outbox;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import libs.ddd.DomainEvent;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "outbox", indexes = @Index(columnList = "aggregate_id, processed_on_utc, id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OutboxMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "event_id", nullable = false, unique = true)
    private UUID eventId;
    @Column(name = "aggregate_id", nullable = false)
    private String aggregateId;
    @Column(nullable = false)
    private String eventType;
    @Column(nullable = false, columnDefinition = "text")
    private String payload;
    @Column(nullable = false)
    private Instant occurredOnUtc;
    @Column(name = "processed_on_utc")
    private Instant processedOnUtc;

    OutboxMessage(String aggregateId, DomainEvent event, String payload) {
        this.aggregateId = aggregateId;
        this.eventId = event.getEventId();
        this.eventType = event.getClass().getSimpleName();
        this.payload = payload;
        this.occurredOnUtc = event.getOccurredOnUtc();
    }

    void markProcessed() {
        processedOnUtc = Instant.now();
    }
}
