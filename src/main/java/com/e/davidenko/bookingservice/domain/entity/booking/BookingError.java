package com.e.davidenko.bookingservice.domain.entity.booking;

import com.e.davidenko.bookingservice.shared.CodedException;

import java.time.LocalDateTime;
import java.util.UUID;

public final class BookingError {
    public static final String BOOKING_ID_REQUIRED = "a11f1154-001";
    public static final String TIME_SLOT_REQUIRED = "a11f1154-006";
    public static final String TIME_BOUNDS_REQUIRED = "a11f1154-007";
    public static final String INVALID_TIME_ORDER = "a11f1154-008";
    public static final String DIFFERENT_DATES = "a11f1154-009";
    public static final String OWNER_REQUIRED = "a11f1154-010";
    public static final String ROOM_ALREADY_BOOKED = "a11f1154-016";
    public static final String SCHEDULE_CHANGED = "a11f1154-017";
    public static final String BOOKING_NOT_FOUND = "a11f1154-019";

    public static CodedException bookingNotFound(UUID id) {
        return new CodedException(BOOKING_NOT_FOUND, "Booking not found (id=%s)".formatted(id));
    }

    public static CodedException roomAlreadyBooked(String code, TimeSlot slot) {
        return new CodedException(ROOM_ALREADY_BOOKED, "Room %s is unavailable from %s to %s"
                .formatted(code, slot.getFrom(), slot.getTo()));
    }

    public static CodedException scheduleChanged(String code) {
        return new CodedException(SCHEDULE_CHANGED, "Schedule changed for room %s. Retry booking.".formatted(code));
    }

    private BookingError() {
    }

    public static CodedException bookingIdRequired() {
        return new CodedException(BOOKING_ID_REQUIRED, "Booking ID is required");
    }

    public static CodedException timeSlotRequired() {
        return new CodedException(TIME_SLOT_REQUIRED, "Time slot is required");
    }

    public static CodedException timeBoundsRequired() {
        return new CodedException(TIME_BOUNDS_REQUIRED, "Both time slot bounds are required");
    }

    public static CodedException invalidTimeOrder(LocalDateTime from, LocalDateTime to) {
        return new CodedException(INVALID_TIME_ORDER,
                "Start must precede end (from=%s, to=%s)".formatted(from, to));
    }

    public static CodedException differentDates(LocalDateTime from, LocalDateTime to) {
        return new CodedException(DIFFERENT_DATES,
                "Time slot must be within one calendar day (from=%s, to=%s)".formatted(from, to));
    }

    public static CodedException ownerRequired() {
        return new CodedException(OWNER_REQUIRED, "Owner is required");
    }

}
