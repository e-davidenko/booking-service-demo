package com.e.davidenko.bookingservice.boundary.model.booking.get;

import com.e.davidenko.bookingservice.domain.entity.booking.BookingStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record BookingView(
        UUID bookingId,
        UUID roomId,
        String roomCode,
        String roomName,
        LocalDateTime from,
        LocalDateTime to,
        BookingStatus status
) {
}
