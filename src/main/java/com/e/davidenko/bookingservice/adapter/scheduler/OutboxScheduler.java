package com.e.davidenko.bookingservice.adapter.scheduler;

import com.e.davidenko.bookingservice.boundary.client.notification.NotificationClient;
import com.e.davidenko.bookingservice.boundary.repository.outbox.NotificationOutboxRepository;
import com.e.davidenko.bookingservice.boundary.repository.outbox.NotificationOutboxRepository.Delivery;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Отправляет уведомления вне транзакции БД. После сбоя между отправкой и фиксацией
 * результата одно и то же событие может быть доставлено повторно.
 */
@Slf4j
@RequiredArgsConstructor
public class OutboxScheduler {
    private final NotificationOutboxRepository outboxRepository;
    private final NotificationClient client;
    private final int batchSize;
    private final int maxAttempts;

    /**
     * Резервирует каждую запись непосредственно перед отправкой, чтобы медленный
     * вызов не расходовал время резервирования следующих записей.
     */
    @Scheduled(fixedDelayString = "${booking.notifications.poll-delay-ms:5000}")
    public void publish() {
        for (int i = 0; i < batchSize && !Thread.currentThread().isInterrupted(); i++) {
            var next = outboxRepository.claim();
            if (next.isEmpty()) {
                return;
            }
            var event = next.get();
            if (processEvent(event)) {
                continue;
            }
            if (!outboxRepository.complete(event)) {
                log.warn("Lost lease after sending notification {}", event.id());
            }
        }
    }

    private boolean processEvent(Delivery event) {
        try {
            client.send(event.id(), event.payload());
        } catch (RuntimeException failure) {
            handleFailure(event, failure);
            return true;
        }
        return false;
    }

    private void handleFailure(Delivery event, RuntimeException failure) {
        if (event.attempt() < maxAttempts || Thread.currentThread().isInterrupted()) {
            boolean rescheduled = outboxRepository.retry(event, failure.toString());
            log.warn("Notification {} attempt {} failed, rescheduled={}", event.id(),
                    event.attempt(), rescheduled, failure);
            return;
        }

        if (outboxRepository.recordIncident(event, failure.toString())) {
            log.error("Notification {} requires attention after {} attempts", event.id(), event.attempt(), failure);
        } else {
            log.warn("Lost lease before recording incident for notification {}", event.id());
        }
    }
}
