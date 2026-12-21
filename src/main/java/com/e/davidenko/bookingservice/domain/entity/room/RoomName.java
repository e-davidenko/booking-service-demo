package com.e.davidenko.bookingservice.domain.entity.room;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Value;

@Value
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class RoomName {
    String value;

    public static RoomName of(String value) {
        if (value == null || value.isBlank()) {
            throw RoomError.roomNameRequired();
        }
        return new RoomName(value);
    }
}
