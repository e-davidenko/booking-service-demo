package com.e.davidenko.bookingservice;

import com.e.davidenko.bookingservice.adapter.scheduler.OutboxScheduler;
import com.e.davidenko.bookingservice.boundary.model.booking.cancel.CancelBookingParams;
import com.e.davidenko.bookingservice.boundary.model.booking.create.CreateBookingParams;
import com.e.davidenko.bookingservice.boundary.repository.outbox.NotificationOutboxRepository;
import com.e.davidenko.bookingservice.boundary.repository.room.RoomRepository;
import com.e.davidenko.bookingservice.boundary.usecase.CancelBookingUseCase;
import com.e.davidenko.bookingservice.boundary.usecase.CreateBookingUseCase;
import com.e.davidenko.bookingservice.domain.entity.room.BookingRoom;
import com.e.davidenko.bookingservice.domain.entity.room.RoomCode;
import com.e.davidenko.bookingservice.domain.entity.room.RoomName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.data.mongodb.core.query.Criteria.where;

@SpringBootTest(properties = "spring.mongodb.database=outbox")
class NotificationOutboxTest extends MongoIntegrationTest {
    @Autowired NotificationOutboxRepository outbox;
    @Autowired CreateBookingUseCase create;
    @Autowired CancelBookingUseCase cancel;
    @Autowired RoomRepository rooms;
    @Autowired ApplicationContext context;

    @Test
    void refusesToAppendEventsOutsideTheBookingTransaction() {
        assertThrows(IllegalTransactionStateException.class, () -> outbox.append(UUID.randomUUID(), List.of()));
    }

    private UUID book() {
        var owner = UUID.randomUUID();
        var code = RoomCode.of(UUID.randomUUID().toString());
        var start = LocalDateTime.of(2026, 12, 18, 14, 0);
        rooms.save(BookingRoom.createRoom(RoomName.of("Atlas"), code));
        insertEmployee(owner, "Anna");
        return UUID.fromString(create.create(new CreateBookingParams(
                code.getValue(), start, start.plusHours(1), owner)).bookingId());
    }

    @Test
    void retriesOnlyFailedDeliveryWithoutHoldingTransactionOrSendingCancellation() {
        assertTrue(context.getBeansOfType(OutboxScheduler.class).isEmpty());
        cancel.cancel(new CancelBookingParams(book()));
        book();
        var calls = new ArrayList<UUID>();
        var worker = new OutboxScheduler(outbox, (id, payload) -> {
            assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
            calls.add(id);
            if (calls.size() == 1) {
                throw new IllegalStateException("Service unavailable");
            }
        }, 1, 3);
        worker.publish();
        assertEquals(1, calls.size());
        worker.publish();
        assertEquals(2, calls.size());
        var failed = calls.getFirst();
        assertNotEquals(failed, calls.getLast());
        assertEquals("PENDING", event(where("_id").is(failed)).getString("status"));
        assertEquals("SKIPPED", event(where("eventType").is("BookingCancelled")).getString("status"));
        var failedEvent = where("_id").is(failed);
        updateEvent(failedEvent, new Update().set("nextAttemptAt", event(failedEvent).getDate("occurredAt")));
        worker.publish();
        assertEquals(List.of(failed, calls.get(1), failed), calls);
        assertTrue(outbox.claim().isEmpty());
    }

    @Test
    void failedDeliveryBecomesAnIncidentAfterThreeAttempts() {
        var bookingId = book();
        var worker = new OutboxScheduler(outbox, (id, payload) -> {
            throw new IllegalStateException("Service unavailable");
        }, 1, 3);

        for (int attempt = 1; attempt <= 3; attempt++) {
            worker.publish();
            var row = event(where("bookingId").is(bookingId));
            assertEquals(attempt, row.get("attempts"));
            assertNull(row.get("lockToken"));
            assertNull(row.get("lockedUntil"));
            if (attempt < 3) {
                assertEquals("PENDING", row.get("status"));
                assertNull(row.get("incidentAt"));
                updateEvent(where("bookingId").is(bookingId), new Update().set("nextAttemptAt", row.getDate("occurredAt")));
            } else {
                assertEquals("INCIDENT", row.get("status"));
                assertNotNull(row.get("incidentAt"));
                assertTrue(row.get("lastError").toString().contains("Service unavailable"));
                assertNull(row.get("processedAt"));
            }
        }
        assertTrue(outbox.claim().isEmpty());
        assertEquals("CONFIRMED", booking(bookingId).getString("status"));
    }

    @Test
    void staleWorkerCannotMarkReclaimedNotificationCompleteOrRescheduleIt() {
        book();
        var first = outbox.claim().orElseThrow();
        assertTrue(outbox.claim().isEmpty());
        var claimed = where("_id").is(first.id());
        updateEvent(claimed, new Update().set("lockedUntil", event(claimed).getDate("occurredAt")));
        var second = outbox.claim().orElseThrow();
        assertEquals(first.id(), second.id());
        assertNotEquals(first.token(), second.token());
        assertEquals(2, second.attempt());
        assertFalse(outbox.complete(first));
        assertFalse(outbox.retry(first, "late error"));
        assertFalse(outbox.recordIncident(first, "late failure"));
        assertTrue(outbox.complete(second));
        assertTrue(outbox.claim().isEmpty());
    }
}
