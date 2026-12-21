package com.e.davidenko.bookingservice.domain;

import com.e.davidenko.bookingservice.domain.entity.booking.*;
import com.e.davidenko.bookingservice.domain.entity.booking.evnets.BookingCancelled;
import com.e.davidenko.bookingservice.domain.entity.booking.evnets.BookingCreated;
import com.e.davidenko.bookingservice.domain.entity.employee.EmployeeError;
import com.e.davidenko.bookingservice.domain.entity.employee.EmployeeId;
import com.e.davidenko.bookingservice.domain.entity.room.BookingRoom;
import com.e.davidenko.bookingservice.domain.entity.room.RoomCode;
import com.e.davidenko.bookingservice.domain.entity.room.RoomError;
import com.e.davidenko.bookingservice.domain.entity.room.RoomName;
import com.e.davidenko.bookingservice.shared.CodedException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class BookingTest {
    private final LocalDateTime start = LocalDateTime.of(2026, 12, 18, 23, 0);
    private final TimeSlot slot = TimeSlot.of(start, start.plusMinutes(59));
    private final EmployeeId owner = EmployeeId.of(UUID.randomUUID());
    private final BookingRoom room = BookingRoom.createRoom(RoomName.of("Atlas"), RoomCode.of("A1"));

    @Test
    void createsBookingWithFreshId() {
        var booking = Booking.createBooking(room, slot, owner);

        assertNotNull(booking.getId().getValue());
        assertNotEquals(booking.getId(), Booking.createBooking(room, slot, owner).getId());
        assertEquals(BookedRoom.from(room), booking.getRoom());
        assertEquals(slot, booking.getTimeSlot());
        assertEquals(owner, booking.getOwner());
    }

    @Test
    void cancellationIsIdempotentAndUsesTheOriginalRoomSnapshot() {
        var booking = Booking.createBooking(room, slot, owner);
        booking.pullDomainEvents();
        room.renameTo(RoomName.of("Orion"));
        assertEquals(RoomName.of("Atlas"), booking.getRoom().getName());
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());

        assertTrue(booking.cancel());
        assertFalse(booking.cancel());
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        var events = booking.pullDomainEvents();
        assertEquals(1, events.size());
        var event = assertInstanceOf(BookingCancelled.class, events.getFirst());
        assertEquals(booking.getId(), event.bookingId());
        assertEquals(room.getId(), event.roomId());
        assertEquals(owner, event.owner());
        assertEquals(slot, event.timeSlot());
    }

    @Test
    void recordsBookingCreatedExactlyOnce() {
        var booking = Booking.createBooking(room, slot, owner);

        var events = booking.pullDomainEvents();
        assertEquals(1, events.size());
        var created = assertInstanceOf(BookingCreated.class, events.getFirst());
        assertEquals(booking.getId(), created.bookingId());
        assertEquals(room.getId(), created.roomId());
        assertEquals(room.getCode(), created.roomCode());
        assertEquals(slot, created.timeSlot());
        assertEquals(owner, created.owner());
        assertNotNull(created.occurredAt());
        assertTrue(booking.pullDomainEvents().isEmpty());
    }

    @Test
    void restoresPersistedStateWithoutEvents() {
        var id = BookingId.of(UUID.randomUUID());
        var booking = Booking.restore(id, room, slot, owner);

        assertEquals(id, booking.getId());
        assertEquals(BookedRoom.from(room), booking.getRoom());
        assertEquals(slot, booking.getTimeSlot());
        assertEquals(owner, booking.getOwner());
        assertTrue(booking.pullDomainEvents().isEmpty());
    }

    @Test
    void requiresPersistedIdWhenRestoring() {
        rejects(BookingError.BOOKING_ID_REQUIRED, () -> Booking.restore(null, room, slot, owner));
    }

    @Test
    void requiresBookingFields() {
        rejects(RoomError.ROOM_REQUIRED, () -> Booking.createBooking(null, slot, owner));
        rejects(BookingError.TIME_SLOT_REQUIRED, () -> Booking.createBooking(room, null, owner));
        rejects(BookingError.OWNER_REQUIRED, () -> Booking.createBooking(room, slot, null));
    }

    @Test
    void requiresIdsAndRoomDetails() {
        rejects(BookingError.BOOKING_ID_REQUIRED, () -> BookingId.of(null));
        rejects(EmployeeError.EMPLOYEE_ID_REQUIRED, () -> EmployeeId.of(null));
        rejects(RoomError.ROOM_NAME_REQUIRED, () -> RoomName.of(" "));
        rejects(RoomError.ROOM_CODE_REQUIRED, () -> RoomCode.of(null));
    }

    @Test
    void requiresIncreasingBoundsWithinSameDate() {
        rejects(BookingError.TIME_BOUNDS_REQUIRED, () -> TimeSlot.of(null, start));
        rejects(BookingError.TIME_BOUNDS_REQUIRED, () -> TimeSlot.of(start, null));
        rejects(BookingError.INVALID_TIME_ORDER, () -> TimeSlot.of(start, start));
        rejects(BookingError.INVALID_TIME_ORDER, () -> TimeSlot.of(start, start.minusMinutes(1)));
        rejects(BookingError.DIFFERENT_DATES, () -> TimeSlot.of(start, start.plusHours(1)));
    }

    @Test
    void roomNameErrorHasStableCode() {
        assertEquals("a11f1154-004", RoomError.roomNameRequired().getCode());
    }

    @Test
    void includesActualBoundsInEachTimeOrderError() {
        var from = LocalDateTime.of(2026, 1, 1, 12, 0);
        var first = assertThrows(CodedException.class, () -> TimeSlot.of(from, from));
        var second = assertThrows(CodedException.class, () -> TimeSlot.of(from, from.minusHours(1)));

        assertNotSame(first, second);
        assertEquals("Start must precede end (from=2026-01-01T12:00, to=2026-01-01T11:00)", second.getMessage());
    }

    private static void rejects(String error, Executable action) {
        assertEquals(error, assertThrows(CodedException.class, action).getCode());
    }
}
