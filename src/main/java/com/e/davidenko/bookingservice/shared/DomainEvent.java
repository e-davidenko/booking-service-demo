package com.e.davidenko.bookingservice.shared;

import java.time.Instant;

/** Факт изменения агрегата. Время события фиксируется в домене до записи в outbox. */
public interface DomainEvent {
    Instant occurredAt();
}
