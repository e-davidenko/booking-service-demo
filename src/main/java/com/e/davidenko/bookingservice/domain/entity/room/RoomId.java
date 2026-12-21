package com.e.davidenko.bookingservice.domain.entity.room;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Value;

import java.util.UUID;

@Value
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class RoomId {
    UUID value;

    public static RoomId newId() {
        return of(UUID.randomUUID());
    }

    public static RoomId of(UUID value) {
        if (value == null) {
            throw RoomError.roomIdRequired();
        }
        return new RoomId(value);
    }
}
