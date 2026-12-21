package com.e.davidenko.bookingservice.boundary.model.room.available;

import java.util.List;

public record GetAvailableRoomsResult(List<RoomView> rooms) {
    public GetAvailableRoomsResult {
        rooms = List.copyOf(rooms);
    }
}
