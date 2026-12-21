package com.e.davidenko.bookingservice.domain.entity.booking;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Value;

import java.util.UUID;

@Value
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class BookingId {
    UUID value;

    public static BookingId newId() {
        return of(UUID.randomUUID());
    }

    public static BookingId of(UUID value) {
        if (value == null) {
            throw BookingError.bookingIdRequired();
        }
        return new BookingId(value);
    }
}
