package com.e.davidenko.bookingservice.adapter.repository.booking;

import com.e.davidenko.bookingservice.adapter.repository.room.RoomJpaRepository;
import com.e.davidenko.bookingservice.adapter.repository.room.RoomPersistenceMapper;
import com.e.davidenko.bookingservice.boundary.repository.booking.BookingRepository;
import com.e.davidenko.bookingservice.boundary.repository.outbox.NotificationOutboxRepository;
import com.e.davidenko.bookingservice.domain.entity.booking.*;
import com.e.davidenko.bookingservice.domain.entity.room.RoomAvailability;
import com.e.davidenko.bookingservice.domain.entity.room.RoomCode;
import com.e.davidenko.bookingservice.domain.entity.room.RoomError;
import com.e.davidenko.bookingservice.domain.entity.room.ScheduleVersion;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class BookingRepositoryAdapter implements BookingRepository {
    private final RoomJpaRepository rooms;
    private final RoomPersistenceMapper roomMapper;
    private final BookingJpaRepository bookings;
    private final NotificationOutboxRepository outbox;
    private final BookingPersistenceMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public Optional<Booking> findById(BookingId id) {
        return bookings.findById(id.getValue()).map(mapper::toDomain);
    }

    @Override
    @Transactional
    public void cancel(Booking booking) {
        if (booking.getStatus() != BookingStatus.CANCELLED) {
            throw new IllegalArgumentException("Expected a cancelled booking");
        }
        var id = booking.getId().getValue();
        if (bookings.cancelConfirmed(id) == 0) {
            return;
        }
        rooms.incrementVersion(booking.getRoom().getId().getValue());
        outbox.append(id, booking.pullDomainEvents());
    }

    /**
     * Читает версию комнаты и интервалы двумя запросами. Уровень изоляции
     * {@code REPEATABLE_READ} обеспечивает общий снимок PostgreSQL для обоих запросов.
     */
    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public RoomAvailability getAvailability(RoomCode code, LocalDate date) {
        var room = rooms.findByCode(code.getValue())
                .orElseThrow(() -> RoomError.roomNotFound(code.getValue()));
        var version = new ScheduleVersion(room.getVersion());
        var occupied = bookings.findIntervals(room.getId(), date.atStartOfDay(), date.plusDays(1).atStartOfDay())
                .stream()
                .map(interval -> TimeSlot.of(interval.getStartsAt(), interval.getEndsAt()))
                .toList();
        return new RoomAvailability(roomMapper.toDomain(room), version, occupied);
    }

    @Override
    @Transactional
    public void add(Booking booking, ScheduleVersion expectedVersion) {
        var room = booking.getRoom();
        if (rooms.incrementVersion(room.getId().getValue(), expectedVersion.value()) == 0) {
            throw BookingError.scheduleChanged(room.getCode().getValue());
        }
        var entity = bookings.save(mapper.toEntity(booking));
        outbox.append(entity.getId(), booking.pullDomainEvents());
    }
}
