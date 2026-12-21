package com.e.davidenko.bookingservice.domain.entity.room;

import com.e.davidenko.bookingservice.domain.entity.booking.BookingError;
import com.e.davidenko.bookingservice.domain.entity.booking.TimeSlot;

import java.util.List;
import java.util.Objects;

/**
 * Состояние комнаты и занятые интервалы за выбранный день на момент чтения.
 * Версия относится ко всей комнате, поэтому изменение брони на другую дату также
 * может потребовать повторной проверки.
 */
public record RoomAvailability(
        BookingRoom room,
        ScheduleVersion version,
        List<TimeSlot> occupiedSlots
) {
    public RoomAvailability {
        if (room == null) {
            throw RoomError.roomRequired();
        }
        Objects.requireNonNull(version, "version");
        occupiedSlots = List.copyOf(occupiedSlots);
    }

    /**
     * Проверяет только пересечение с переданными занятыми интервалами.
     * Вызывающий код отдельно проверяет архивность комнаты.
     *
     * @param requested интервал за тот же день, для которого загружено расписание
     */
    public boolean isAvailable(TimeSlot requested) {
        if (requested == null) {
            throw BookingError.timeSlotRequired();
        }
        return occupiedSlots.stream().noneMatch(requested::overlaps);
    }
}
