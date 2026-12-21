package com.e.davidenko.bookingservice.domain.entity.booking.evnets;

import com.e.davidenko.bookingservice.domain.entity.booking.BookingId;
import com.e.davidenko.bookingservice.domain.entity.booking.TimeSlot;
import com.e.davidenko.bookingservice.domain.entity.employee.EmployeeId;
import com.e.davidenko.bookingservice.domain.entity.room.RoomCode;
import com.e.davidenko.bookingservice.domain.entity.room.RoomId;
import com.e.davidenko.bookingservice.shared.DomainEvent;

import java.time.Instant;

public record BookingCancelled(
        BookingId bookingId,
        RoomId roomId,
        RoomCode roomCode,
        TimeSlot timeSlot,
        EmployeeId owner,
        Instant occurredAt
) implements DomainEvent {
}
