package com.e.davidenko.bookingservice.adapter.repository.outbox;

import com.e.davidenko.bookingservice.shared.DomainEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

@Component
@RequiredArgsConstructor
class OutboxPersistenceMapper {
    private final ObjectMapper json;

    BookingOutboxDocument toDocument(UUID bookingId, DomainEvent event) {
        var eventType = event.getClass().getSimpleName();
        return BookingOutboxDocument.builder()
                .id(UUID.randomUUID())
                .status("BookingCreated".equals(eventType) ? "PENDING" : "SKIPPED")
                .nextAttemptAt(event.occurredAt())
                .bookingId(bookingId)
                .eventType(eventType)
                .occurredAt(event.occurredAt())
                .payload(json.writeValueAsString(event))
                .build();
    }
}
