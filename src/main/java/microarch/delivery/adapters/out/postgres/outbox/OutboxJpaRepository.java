package microarch.delivery.adapters.out.postgres.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface OutboxJpaRepository extends JpaRepository<OutboxMessage, Long> {
    // Keep completion behind assignment, including when another worker holds its row lock.
    @Query(value = """
            select m.* from outbox m
            where m.processed_on_utc is null and not exists (
                select 1 from outbox earlier where earlier.aggregate_id = m.aggregate_id
                and earlier.processed_on_utc is null and earlier.id < m.id
            )
            order by m.id limit 20 for update of m skip locked
            """, nativeQuery = true)
    List<OutboxMessage> lockPending();
}
