package com.e.davidenko.bookingservice.adapter.repository.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

interface BookingOutboxJpaRepository extends JpaRepository<BookingOutboxEntity, UUID> {
    /**
     * Захватывает одну запись до конца транзакции, пропуская заблокированные строки.
     * Задания с истёкшим сроком резервирования снова доступны после сбоя обработчика.
     */
    @Query(value = """
            SELECT * FROM booking_outbox
            WHERE event_type = 'BookingCreated'
              AND ((status = 'PENDING' AND next_attempt_at <= :now)
                OR (status = 'PROCESSING' AND locked_until <= :now))
            ORDER BY next_attempt_at, id
            LIMIT 1 FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    Optional<BookingOutboxEntity> lockNext(Instant now);

    @Modifying
    @Query("""
            UPDATE BookingOutboxEntity e
            SET e.status = 'PROCESSED', e.processedAt = :now, e.lastError = null,
                e.lockedUntil = null, e.lockToken = null
            WHERE e.id = :id AND e.lockToken = :token AND e.lockedUntil > :now
            """)
    int complete(UUID id, UUID token, Instant now);

    @Modifying
    @Query("""
            UPDATE BookingOutboxEntity e
            SET e.status = 'PENDING', e.nextAttemptAt = :retryAt, e.lastError = :error,
                e.lockedUntil = null, e.lockToken = null
            WHERE e.id = :id AND e.lockToken = :token AND e.lockedUntil > :now
            """)
    int retry(UUID id, UUID token, Instant now, Instant retryAt, String error);

    @Modifying
    @Query("""
            UPDATE BookingOutboxEntity e
            SET e.status = 'INCIDENT', e.incidentAt = :now, e.lastError = :error,
                e.lockedUntil = null, e.lockToken = null
            WHERE e.id = :id AND e.lockToken = :token AND e.lockedUntil > :now
            """)
    int recordIncident(UUID id, UUID token, Instant now, String error);
}
