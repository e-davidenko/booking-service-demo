package com.e.davidenko.bookingservice.adapter.repository.outbox;

import com.e.davidenko.bookingservice.boundary.repository.outbox.NotificationOutboxRepository;
import com.e.davidenko.bookingservice.shared.DomainEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Резервирует событие на минуту. При сбое удваивает задержку между попытками
 * от пяти секунд до часа. Токен защищает результат новой попытки от позднего
 * ответа предыдущего обработчика.
 */
@Repository
@Transactional
@RequiredArgsConstructor
public class NotificationOutboxRepositoryAdapter implements NotificationOutboxRepository {
    private final BookingOutboxJpaRepository events;
    private final OutboxPersistenceMapper mapper;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void append(UUID bookingId, List<DomainEvent> pending) {
        events.saveAll(pending.stream()
                .map(event -> mapper.toEntity(bookingId, event))
                .toList());
    }

    @Override
    public Optional<Delivery> claim() {
        var now = Instant.now();
        return events.lockNext(now).map(event -> event.claimUntil(now.plusSeconds(60)));
    }

    @Override
    public boolean complete(Delivery delivery) {
        return events.complete(delivery.id(), delivery.token(), Instant.now()) == 1;
    }

    @Override
    public boolean retry(Delivery delivery, String error) {
        var now = Instant.now();
        long delay = Math.min(3600, 5L << Math.min(10, delivery.attempt() - 1));
        return events.retry(delivery.id(), delivery.token(), now, now.plusSeconds(delay),
                truncate(error)) == 1;
    }

    @Override
    public boolean recordIncident(Delivery delivery, String error) {
        return events.recordIncident(delivery.id(), delivery.token(), Instant.now(), truncate(error)) == 1;
    }

    private static String truncate(String error) {
        return error.substring(0, Math.min(512, error.length()));
    }
}
