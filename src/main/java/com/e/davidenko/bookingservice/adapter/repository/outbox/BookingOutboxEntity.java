package com.e.davidenko.bookingservice.adapter.repository.outbox;

import com.e.davidenko.bookingservice.boundary.repository.outbox.NotificationOutboxRepository.Delivery;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Builder(access = AccessLevel.PACKAGE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Entity
@Table(name = "booking_outbox")
public class BookingOutboxEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;

    @Column(name = "event_type", nullable = false)
    private String eventType;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(nullable = false, columnDefinition = "text")
    private String payload;

    @Column(nullable = false)
    private String status;
    private int attempts;
    private Instant nextAttemptAt;
    private Instant lockedUntil;
    private UUID lockToken;
    private Instant processedAt;
    private Instant incidentAt;
    private String lastError;

    @PrePersist
    private void initializeDelivery() {
        status = "BookingCreated".equals(eventType) ? "PENDING" : "SKIPPED";
        nextAttemptAt = occurredAt;
    }

    Delivery claimUntil(Instant expiry) {
        status = "PROCESSING";
        lockedUntil = expiry;
        lockToken = UUID.randomUUID();
        attempts++;
        return new Delivery(id, lockToken, payload, attempts);
    }
}
