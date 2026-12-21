package com.e.davidenko.bookingservice.domain.entity.booking;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Value;

import java.time.LocalDateTime;

/**
 * Интервал {@code [from, to)} в пределах одного календарного дня.
 * Начало должно быть строго раньше конца. Соприкосновение границ допускается.
 */
@Value
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class TimeSlot {
    LocalDateTime from;
    LocalDateTime to;

    public static TimeSlot of(LocalDateTime from, LocalDateTime to) {
        if (from == null || to == null) {
            throw BookingError.timeBoundsRequired();
        }
        if (!from.isBefore(to)) {
            throw BookingError.invalidTimeOrder(from, to);
        }
        if (!from.toLocalDate().equals(to.toLocalDate())) {
            throw BookingError.differentDates(from, to);
        }
        return new TimeSlot(from, to);
    }

    /** Возвращает {@code true}, если общая часть интервалов имеет положительную длительность. */
    public boolean overlaps(TimeSlot other) {
        if (other == null) {
            throw BookingError.timeSlotRequired();
        }
        return from.isBefore(other.to) && other.from.isBefore(to);
    }
}
