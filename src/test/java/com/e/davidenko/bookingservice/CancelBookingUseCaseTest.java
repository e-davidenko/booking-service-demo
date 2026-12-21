package com.e.davidenko.bookingservice;

import com.e.davidenko.bookingservice.boundary.model.booking.cancel.CancelBookingParams;
import com.e.davidenko.bookingservice.boundary.model.booking.create.CreateBookingParams;
import com.e.davidenko.bookingservice.boundary.repository.booking.BookingRepository;
import com.e.davidenko.bookingservice.boundary.repository.room.RoomRepository;
import com.e.davidenko.bookingservice.boundary.usecase.CancelBookingUseCase;
import com.e.davidenko.bookingservice.boundary.usecase.CreateBookingUseCase;
import com.e.davidenko.bookingservice.domain.entity.booking.Booking;
import com.e.davidenko.bookingservice.domain.entity.booking.BookingError;
import com.e.davidenko.bookingservice.domain.entity.booking.BookingId;
import com.e.davidenko.bookingservice.domain.entity.booking.BookingStatus;
import com.e.davidenko.bookingservice.domain.entity.booking.TimeSlot;
import com.e.davidenko.bookingservice.domain.entity.employee.EmployeeId;
import com.e.davidenko.bookingservice.domain.entity.room.BookingRoom;
import com.e.davidenko.bookingservice.domain.entity.room.RoomCode;
import com.e.davidenko.bookingservice.domain.entity.room.RoomName;
import com.e.davidenko.bookingservice.shared.CodedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class CancelBookingUseCaseTest extends MongoIntegrationTest {
    @Autowired CreateBookingUseCase create;
    @Autowired CancelBookingUseCase cancel;
    @Autowired BookingRepository bookings;
    @Autowired RoomRepository rooms;
    @Autowired TransactionTemplate transaction;

    private final RoomCode code = RoomCode.of(UUID.randomUUID().toString());
    private final UUID owner = UUID.randomUUID();
    private final LocalDateTime start = LocalDateTime.of(2026, 12, 18, 14, 0);
    private final CreateBookingParams request = new CreateBookingParams(code.getValue(), start, start.plusHours(1), owner);
    private CancelBookingParams params;

    @BeforeEach
    void confirm() {
        rooms.save(BookingRoom.createRoom(RoomName.of("Atlas"), code));
        insertEmployee(owner, "Anna");
        params = new CancelBookingParams(UUID.fromString(create.create(request).bookingId()));
    }

    private Booking reload() {
        return bookings.findById(BookingId.of(params.bookingId())).orElseThrow();
    }

    private long cancellationCount() {
        return count("booking_outbox", eventOf(params.bookingId(), "BookingCancelled"));
    }

    private long version() {
        return bookings.getAvailability(code, start.toLocalDate()).version().value();
    }

    @Test
    void cancellationReleasesTimeExactlyOnce() {
        long initial = version();
        cancel.cancel(params);
        cancel.cancel(params);
        var cancelled = reload();
        assertEquals(BookingStatus.CANCELLED, cancelled.getStatus());
        assertTrue(cancelled.pullDomainEvents().isEmpty());
        assertEquals(1, cancellationCount());
        assertEquals(initial + 1, version());
        assertNotEquals(params.bookingId().toString(), create.create(request).bookingId());
    }

    @Test
    void unknownBookingIsRejected() {
        var unknown = new CancelBookingParams(UUID.randomUUID());
        assertEquals(BookingError.BOOKING_NOT_FOUND,
                assertThrows(CodedException.class, () -> cancel.cancel(unknown)).getCode());
    }

    @Test
    void cancelledBookingRetainsSnapshotAfterRoomReplacement() {
        var oldId = reload().getRoom().getId();
        rooms.delete(code);
        rooms.save(BookingRoom.createRoom(RoomName.of("Orion"), code));
        var replacementVersion = version();
        cancel.cancel(params);
        assertEquals(oldId, reload().getRoom().getId());
        assertEquals(BookingStatus.CANCELLED, reload().getStatus());
        assertEquals(replacementVersion, version());
    }

    @Test
    void rollsBackStatusVersionAndEventTogether() {
        var initial = version();
        transaction.executeWithoutResult(status -> {
            cancel.cancel(params);
            status.setRollbackOnly();
        });
        assertEquals(BookingStatus.CONFIRMED, reload().getStatus());
        assertEquals(initial, version());
        assertEquals(0, cancellationCount());
    }

    @Test
    void simultaneousCancellationsProduceOneEventAndOneVersionChange() throws Exception {
        var initial = version();
        var barrier = new CyclicBarrier(2);
        Callable<Void> attempt = () -> {
            var booking = reload();
            assertTrue(booking.cancel());
            barrier.await(10, TimeUnit.SECONDS);
            bookings.cancel(booking);
            return null;
        };
        try (var pool = Executors.newFixedThreadPool(2)) {
            var left = pool.submit(attempt);
            var right = pool.submit(attempt);
            left.get(15, TimeUnit.SECONDS);
            right.get(15, TimeUnit.SECONDS);
        }
        assertEquals(BookingStatus.CANCELLED, reload().getStatus());
        assertEquals(1, cancellationCount());
        assertEquals(initial + 1, version());
    }

    @Test
    void simultaneousCreationAndCancellationNeverLoseScheduleChanges() throws Exception {
        var prior = bookings.getAvailability(code, start.toLocalDate());
        var next = TimeSlot.of(start.plusHours(1), start.plusHours(2));
        assertTrue(prior.isAvailable(next));
        var booking = Booking.createBooking(prior.room(), next, EmployeeId.of(owner));
        var barrier = new CyclicBarrier(2);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var cancelling = pool.submit(() -> {
                barrier.await(10, TimeUnit.SECONDS);
                cancel.cancel(params);
                return true;
            });
            var creating = pool.submit(() -> {
                barrier.await(10, TimeUnit.SECONDS);
                try {
                    bookings.add(booking, prior.version());
                    return true;
                } catch (CodedException error) {
                    assertEquals(BookingError.SCHEDULE_CHANGED, error.getCode());
                    return false;
                }
            });
            cancelling.get(15, TimeUnit.SECONDS);
            if (!creating.get(15, TimeUnit.SECONDS)) {
                create.create(new CreateBookingParams(code.getValue(), next.getFrom(), next.getTo(), owner));
            }
        }
        var result = bookings.getAvailability(code, start.toLocalDate());
        assertEquals(prior.version().value() + 2, result.version().value());
        assertTrue(result.isAvailable(TimeSlot.of(start, start.plusHours(1))));
        assertFalse(result.isAvailable(next));
        assertEquals(1, cancellationCount());
    }
}
