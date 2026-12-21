package com.e.davidenko.bookingservice.domain;

import com.e.davidenko.bookingservice.domain.entity.booking.BookingError;
import com.e.davidenko.bookingservice.shared.CodedException;
import com.e.davidenko.bookingservice.domain.entity.booking.TimeSlot;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class TimeSlotTest {
    private final LocalDateTime start = LocalDateTime.of(2026, 12, 18, 10, 0);
    private final TimeSlot slot = TimeSlot.of(start, start.plusHours(1));

    @Test
    void detectsPartialOverlapInBothDirections() {
        var other = TimeSlot.of(start.plusMinutes(30), start.plusHours(2));

        assertTrue(slot.overlaps(other));
        assertTrue(other.overlaps(slot));
    }

    @Test
    void detectsContainedAndIdenticalSlots() {
        var inner = TimeSlot.of(start.plusMinutes(10), start.plusMinutes(20));

        assertTrue(slot.overlaps(inner));
        assertTrue(inner.overlaps(slot));
        assertTrue(slot.overlaps(slot));
    }

    @Test
    void allowsBackToBackBookings() {
        var next = TimeSlot.of(slot.getTo(), start.plusHours(2));

        assertFalse(slot.overlaps(next));
        assertFalse(next.overlaps(slot));
    }

    @Test
    void distinguishesDates() {
        var tomorrow = TimeSlot.of(start.plusDays(1), slot.getTo().plusDays(1));

        assertFalse(slot.overlaps(tomorrow));
    }

    @Test
    void requiresOtherSlot() {
        assertEquals(BookingError.TIME_SLOT_REQUIRED,
                assertThrows(CodedException.class, () -> slot.overlaps(null)).getCode());
    }
}
