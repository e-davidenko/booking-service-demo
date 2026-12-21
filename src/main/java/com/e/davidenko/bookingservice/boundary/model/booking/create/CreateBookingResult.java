package com.e.davidenko.bookingservice.boundary.model.booking.create;

/**
 * Результат подтверждения брони.
 *
 * @param bookingId строковое представление UUID созданной брони
 *
 * @author e-davidenko
 * @since 18.12.2026
 */
public record CreateBookingResult(
        String bookingId
) {
}
