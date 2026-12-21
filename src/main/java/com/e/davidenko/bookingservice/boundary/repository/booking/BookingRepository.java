package com.e.davidenko.bookingservice.boundary.repository.booking;

import com.e.davidenko.bookingservice.domain.entity.booking.Booking;
import com.e.davidenko.bookingservice.domain.entity.booking.BookingId;
import com.e.davidenko.bookingservice.domain.entity.room.RoomAvailability;
import com.e.davidenko.bookingservice.domain.entity.room.RoomCode;
import com.e.davidenko.bookingservice.domain.entity.room.ScheduleVersion;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Сохраняет изменения брони, версии расписания и события outbox в одной транзакции.
 * После отката экземпляр агрегата с извлечёнными событиями следует отбросить.
 */
public interface BookingRepository {
    Optional<Booking> findById(BookingId id);

    /**
     * Сохраняет результат {@link Booking#cancel()}. Если другая транзакция уже отменила
     * бронь, повторная запись не меняет расписание и не создаёт второе событие.
     */
    void cancel(Booking booking);

    /** Загружает комнату, её версию и подтверждённые брони за день из одного снимка данных. */
    RoomAvailability getAvailability(RoomCode code, LocalDate date);

    /**
     * Добавляет новую бронь, только если версия комнаты совпадает с проверенной.
     *
     * @param expectedVersion версия из того же снимка, на котором проверяли интервал
     * @throws com.e.davidenko.bookingservice.shared.CodedException если комната удалена
     *         или её версия изменилась с момента проверки
     */
    void add(Booking booking, ScheduleVersion expectedVersion);
}
