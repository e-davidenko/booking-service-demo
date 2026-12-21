package com.e.davidenko.bookingservice.adapter.query;

import com.e.davidenko.bookingservice.adapter.repository.booking.BookingDocument;
import com.e.davidenko.bookingservice.adapter.repository.outbox.BookingOutboxDocument;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

@Profile("demo")
@Repository
@RequiredArgsConstructor
public class NotificationIncidents {
    private final MongoTemplate mongo;

    public record Incident(UUID id, UUID bookingId, String roomName, String bookingStatus,
                           OffsetDateTime incidentAt, int attempts, String lastError,
                           OffsetDateTime handledAt, String status) {}

    public List<Incident> find(UUID bookingId, boolean handled, long offset, int limit) {
        var filter = where("eventType").is("BookingCreated").and("status").is(handled ? "HANDLED_MANUALLY" : "INCIDENT");
        if (bookingId != null) {
            filter.and("bookingId").is(bookingId);
        }
        var events = mongo.find(query(filter).with(Sort.by(Sort.Direction.DESC, "incidentAt", "id"))
                .skip(offset).limit(limit), BookingOutboxDocument.class);
        if (events.isEmpty()) {
            return List.of();
        }
        var ids = events.stream().map(BookingOutboxDocument::getBookingId).distinct().toList();
        var bookings = mongo.find(query(where("id").in(ids)), BookingDocument.class).stream()
                .collect(Collectors.toMap(BookingDocument::getId, Function.identity()));
        return events.stream()
                .filter(event -> bookings.containsKey(event.getBookingId()))
                .map(event -> {
                    var booking = bookings.get(event.getBookingId());
                    return new Incident(event.getId(), event.getBookingId(), booking.getRoomName(),
                            booking.getStatus().name(), asOffset(event.getIncidentAt()), event.getAttempts(),
                            event.getLastError(), asOffset(event.getHandledAt()), event.getStatus());
                }).toList();
    }

    public boolean requeue(UUID id, OffsetDateTime incidentAt) {
        var update = new Update().set("status", "PENDING").set("attempts", 0).currentDate("nextAttemptAt")
                .unset("incidentAt").unset("lastError");
        return mongo.updateFirst(occurrence(id, incidentAt), update, BookingOutboxDocument.class).getModifiedCount() == 1;
    }

    public boolean markHandled(UUID id, OffsetDateTime incidentAt) {
        var update = new Update().set("status", "HANDLED_MANUALLY").currentDate("handledAt");
        return mongo.updateFirst(occurrence(id, incidentAt), update, BookingOutboxDocument.class).getModifiedCount() == 1;
    }

    private static Query occurrence(UUID id, OffsetDateTime incidentAt) {
        return query(where("id").is(id).and("eventType").is("BookingCreated")
                .and("status").is("INCIDENT").and("incidentAt").is(incidentAt.toInstant()));
    }

    private static OffsetDateTime asOffset(Instant instant) {
        return instant == null ? null : instant.atOffset(ZoneOffset.UTC);
    }
}
