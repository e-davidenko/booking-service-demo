package com.e.davidenko.bookingservice.boundary.model.booking.get;

import java.util.List;

public record GetMyBookingsResult(List<BookingView> bookings) {
    public GetMyBookingsResult {
        bookings = List.copyOf(bookings);
    }
}
