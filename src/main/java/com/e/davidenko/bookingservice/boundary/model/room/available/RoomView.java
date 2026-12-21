package com.e.davidenko.bookingservice.boundary.model.room.available;

import java.util.UUID;

public record RoomView(UUID roomId, String code, String name) {
}
