package com.e.davidenko.bookingservice.domain.entity.booking;

import com.e.davidenko.bookingservice.domain.entity.booking.evnets.BookingCancelled;
import com.e.davidenko.bookingservice.domain.entity.booking.evnets.BookingCreated;
import com.e.davidenko.bookingservice.domain.entity.employee.EmployeeId;
import com.e.davidenko.bookingservice.domain.entity.room.BookingRoom;
import com.e.davidenko.bookingservice.domain.entity.room.RoomError;
import com.e.davidenko.bookingservice.shared.DomainEvent;
import lombok.AccessLevel;
import lombok.Getter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Агрегат бронирования. Хранит сведения о комнате на момент подтверждения.
 * Изменения статуса и новые события сохраняются вместе.
 *
 * @author e-davidenko
 * @since 18.12.2026
 */
@Getter
public final class Booking {

    private final BookingId id;
    private final BookedRoom room;
    private final TimeSlot timeSlot;
    private final EmployeeId owner;
    private BookingStatus status;

    @Getter(AccessLevel.NONE)
    private final List<DomainEvent> domainEvents = new ArrayList<>();

    private Booking(BookingId id, BookedRoom room, TimeSlot timeSlot, EmployeeId employeeId, BookingStatus status) {
        if (id == null) {
            throw BookingError.bookingIdRequired();
        }
        if (room == null) {
            throw RoomError.roomRequired();
        }
        if (timeSlot == null) {
            throw BookingError.timeSlotRequired();
        }
        if (employeeId == null) {
            throw BookingError.ownerRequired();
        }
        this.id = id;
        this.room = room;
        this.timeSlot = timeSlot;
        this.owner = employeeId;
        this.status = java.util.Objects.requireNonNull(status);
    }

    /**
     * Создаёт подтверждённую бронь с новым идентификатором и событием {@link BookingCreated}.
     * Вызывающий код проверяет доступность комнаты до создания агрегата.
     */
    public static Booking createBooking(
            BookingRoom room,
            TimeSlot timeSlot,
            EmployeeId employeeId
    ) {
        var booking = new Booking(BookingId.newId(), BookedRoom.from(room), timeSlot, employeeId, BookingStatus.CONFIRMED);
        booking.domainEvents.add(new BookingCreated(
                booking.id, room.getId(), room.getCode(), timeSlot, employeeId, Instant.now()));
        return booking;
    }

    /** Восстанавливает подтверждённую бронь без события создания. */
    public static Booking restore(
            BookingId id,
            BookingRoom room,
            TimeSlot timeSlot,
            EmployeeId employeeId
    ) {
        return restore(id, BookedRoom.from(room), timeSlot, employeeId, BookingStatus.CONFIRMED);
    }

    /** Восстанавливает сохранённый статус и снимок комнаты без повторной генерации событий. */
    public static Booking restore(
            BookingId id,
            BookedRoom room,
            TimeSlot timeSlot,
            EmployeeId employeeId,
            BookingStatus status
    ) {
        return new Booking(id, room, timeSlot, employeeId, status);
    }

    /**
     * При первом переходе в отменённое состояние регистрирует {@link BookingCancelled}.
     *
     * @return {@code true}, если статус изменился и отмену нужно сохранить
     */
    public boolean cancel() {
        if (status == BookingStatus.CANCELLED) {
            return false;
        }
        status = BookingStatus.CANCELLED;
        domainEvents.add(new BookingCancelled(id, room.getId(), room.getCode(), timeSlot, owner, Instant.now()));
        return true;
    }

    /**
     * Извлекает события и сразу очищает их в агрегате. Откат транзакции не восстанавливает
     * очередь в памяти, поэтому при повторной попытке нужен новый экземпляр агрегата.
     *
     * @return неизменяемый список в порядке возникновения событий
     */
    public List<DomainEvent> pullDomainEvents() {
        var events = List.copyOf(domainEvents);
        domainEvents.clear();
        return events;
    }
}
