package com.e.davidenko.bookingservice.adapter.repository.outbox;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Builder(access = AccessLevel.PACKAGE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
@Document("booking_outbox")
public class BookingOutboxDocument {
    @Id
    private UUID id;

    private UUID bookingId;

    private String eventType;

    private Instant occurredAt;

    private String payload;

    private String status;
    private int attempts;
    private Instant nextAttemptAt;
    private Instant lockedUntil;
    private UUID lockToken;
    private Instant processedAt;
    private Instant incidentAt;
    private String lastError;
    private Instant handledAt;
}
