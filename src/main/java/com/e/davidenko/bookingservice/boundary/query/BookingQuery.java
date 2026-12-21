package com.e.davidenko.bookingservice.boundary.query;

import com.e.davidenko.bookingservice.boundary.model.booking.get.BookingView;

import java.util.List;
import java.util.UUID;

public interface BookingQuery {
    List<BookingView> findByOwner(UUID ownerId);
}
