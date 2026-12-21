package com.e.davidenko.bookingservice.boundary.model.booking.cancel;

import java.util.UUID;

public record CancelBookingParams(UUID bookingId) {
}
