package com.e.davidenko.bookingservice.boundary.model.room.available;

import java.time.LocalDateTime;

public record GetAvailableRoomsParams(LocalDateTime from, LocalDateTime to) {
}
