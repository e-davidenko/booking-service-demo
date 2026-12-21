package com.e.davidenko.bookingservice.domain;

import com.e.davidenko.bookingservice.domain.entity.booking.TimeSlot;
import com.e.davidenko.bookingservice.domain.entity.room.RoomAvailability;
import com.e.davidenko.bookingservice.domain.entity.room.RoomCode;
import com.e.davidenko.bookingservice.domain.entity.room.BookingRoom;
import com.e.davidenko.bookingservice.domain.entity.room.RoomName;
import com.e.davidenko.bookingservice.domain.entity.room.ScheduleVersion;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RoomAvailabilityTest {
    private final LocalDateTime start = LocalDateTime.of(2026, 12, 18, 14, 0);
    private final TimeSlot occupied = TimeSlot.of(start, start.plusHours(1));
    private final RoomAvailability schedule = new RoomAvailability(
            BookingRoom.createRoom(RoomName.of("Atlas"), RoomCode.of("A1")), new ScheduleVersion(1), List.of(occupied));

    @Test
    void returnsFalseForOverlappingSlots() {
        assertFalse(schedule.isAvailable(occupied));
        assertFalse(schedule.isAvailable(TimeSlot.of(start.plusMinutes(30), start.plusMinutes(90))));
    }

    @Test
    void allowsAdjacentSlots() {
        assertTrue(schedule.isAvailable(TimeSlot.of(start.minusHours(1), start)));
        assertTrue(schedule.isAvailable(TimeSlot.of(start.plusHours(1), start.plusHours(2))));
    }

    @Test
    void emptyScheduleIsAvailable() {
        var empty = new RoomAvailability(schedule.room(), new ScheduleVersion(0), List.of());
        assertTrue(empty.isAvailable(occupied));
    }
}
