package com.e.davidenko.bookingservice.domain.entity.room;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Value;

@Value
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class RoomCode {
    String value;

    public static RoomCode of(String value) {
        if (value == null || value.isBlank()) {
            throw RoomError.roomCodeRequired();
        }
        return new RoomCode(value);
    }
}
