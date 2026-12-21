package com.e.davidenko.bookingservice;

import com.e.davidenko.bookingservice.domain.entity.booking.Booking;
import com.e.davidenko.bookingservice.domain.entity.booking.TimeSlot;
import com.e.davidenko.bookingservice.domain.entity.employee.EmployeeId;
import com.e.davidenko.bookingservice.domain.entity.room.*;
import com.e.davidenko.bookingservice.boundary.repository.booking.BookingRepository;
import com.e.davidenko.bookingservice.boundary.repository.room.RoomRepository;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.data.mongodb.core.query.Criteria.where;

@SpringBootTest
class BookingPersistenceTest extends MongoIntegrationTest {
    @Autowired BookingRepository repository;
    @Autowired RoomRepository rooms;
    @Autowired TransactionTemplate transaction;

    private final LocalDateTime start = LocalDateTime.of(2026, 12, 18, 12, 0);
    private final BookingRoom room = BookingRoom.createRoom(RoomName.of("Atlas"), RoomCode.of(UUID.randomUUID().toString()));
    private final Booking booking = Booking.createBooking(room,
            TimeSlot.of(start, start.plusHours(1)), EmployeeId.of(UUID.randomUUID()));
    private final UUID id = booking.getId().getValue();

    private ScheduleVersion version;

    @BeforeEach
    void prepareRoom() {
        rooms.save(room);
        version = repository.getAvailability(booking.getRoom().getCode(), start.toLocalDate()).version();
    }

    @Test
    void drainsEventsBeforeCommitAndPersistsBothRecords() {
        transaction.executeWithoutResult(status -> {
            repository.add(booking, version);
            assertTrue(booking.pullDomainEvents().isEmpty());
        });

        assertEquals(1, bookingCount());
        var payload = event(eventOf(id, "BookingCreated")).getString("payload");
        assertTrue(payload.contains(id.toString()));
    }

    @Test
    void preservesSubMillisecondTimeSlotAndItsOverlap() {
        var from = start.plusNanos(100);
        var slot = TimeSlot.of(from, from.plusNanos(200));
        var precise = Booking.createBooking(room, slot, booking.getOwner());

        repository.add(precise, version);

        assertEquals(slot, repository.findById(precise.getId()).orElseThrow().getTimeSlot());
        var availability = repository.getAvailability(room.getCode(), start.toLocalDate());
        assertFalse(availability.isAvailable(TimeSlot.of(start, from.plusNanos(1))));
        assertTrue(availability.isAvailable(TimeSlot.of(start, from)));
    }

    @Test
    void duplicateIdCannotOverwriteExistingBooking() {
        repository.add(booking, version);
        var otherRoom = BookingRoom.createRoom(RoomName.of("Orion"), RoomCode.of("B2"));
        rooms.save(otherRoom);
        var otherVersion = repository.getAvailability(otherRoom.getCode(), start.toLocalDate()).version();
        var duplicate = Booking.restore(booking.getId(), otherRoom, booking.getTimeSlot(), booking.getOwner());

        assertThrows(DataIntegrityViolationException.class, () -> repository.add(duplicate, otherVersion));
        assertEquals(booking.getRoom().getCode().getValue(), booking(id).getString("roomCode"));
    }

    @Test
    void failedEventInsertRollsBackBookingAndAllowsRetryWithFreshAggregate() {
        setOutboxValidator(new Document("bookingId", new Document("$ne", id)));
        try {
            assertThrows(DataIntegrityViolationException.class, () -> repository.add(booking, version));
        } finally {
            setOutboxValidator(new Document());
        }
        assertEquals(0, bookingCount());
        var retry = Booking.createBooking(room, booking.getTimeSlot(), booking.getOwner());
        repository.add(retry, version);
        assertNotNull(booking(retry.getId().getValue()));
        assertEquals(1, count("booking_outbox", eventOf(retry.getId().getValue(), "BookingCreated")));
    }

    @Test
    void outerRollbackDiscardsBothRecords() {
        transaction.executeWithoutResult(status -> {
            repository.add(booking, version);
            status.setRollbackOnly();
        });
        assertEquals(0, bookingCount());
        assertEquals(0, count("booking_outbox", where("bookingId").is(id)));
        assertTrue(booking.pullDomainEvents().isEmpty());
    }

    private void setOutboxValidator(Document validator) {
        mongo.executeCommand(new Document("collMod", "booking_outbox").append("validator", validator));
    }

    private long bookingCount() {
        return count("bookings", where("_id").is(id));
    }
}
