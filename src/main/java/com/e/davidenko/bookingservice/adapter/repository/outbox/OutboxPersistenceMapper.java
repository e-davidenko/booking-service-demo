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

    BookingOutboxEntity toEntity(UUID bookingId, DomainEvent event) {
        return BookingOutboxEntity.builder()
                .bookingId(bookingId)
                .eventType(event.getClass().getSimpleName())
                .occurredAt(event.occurredAt())
                .payload(json.writeValueAsString(event))
                .build();
    }
}
