package com.e.davidenko.bookingservice.boundary.query;

import com.e.davidenko.bookingservice.boundary.model.room.available.RoomView;

import java.time.LocalDateTime;
import java.util.List;

public interface RoomAvailabilityQuery {
    List<RoomView> findAvailable(LocalDateTime requestedStart, LocalDateTime requestedEnd);
}
