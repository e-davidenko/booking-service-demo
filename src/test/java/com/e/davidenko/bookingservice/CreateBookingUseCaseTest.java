package com.e.davidenko.bookingservice;

import com.e.davidenko.bookingservice.boundary.model.booking.create.CreateBookingParams;
import com.e.davidenko.bookingservice.boundary.repository.booking.BookingRepository;
import com.e.davidenko.bookingservice.boundary.repository.room.RoomRepository;
import com.e.davidenko.bookingservice.boundary.usecase.CreateBookingUseCase;
import com.e.davidenko.bookingservice.domain.entity.booking.Booking;
import com.e.davidenko.bookingservice.domain.entity.booking.BookingError;
import com.e.davidenko.bookingservice.domain.entity.booking.TimeSlot;
import com.e.davidenko.bookingservice.domain.entity.employee.EmployeeError;
import com.e.davidenko.bookingservice.domain.entity.employee.EmployeeId;
import com.e.davidenko.bookingservice.domain.entity.room.BookingRoom;
import com.e.davidenko.bookingservice.domain.entity.room.RoomCode;
import com.e.davidenko.bookingservice.domain.entity.room.RoomError;
import com.e.davidenko.bookingservice.domain.entity.room.RoomName;
import com.e.davidenko.bookingservice.shared.CodedException;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.data.mongodb.core.query.Query.query;
import static org.springframework.data.mongodb.core.query.Criteria.where;

@SpringBootTest
class CreateBookingUseCaseTest extends MongoIntegrationTest {
    @Autowired CreateBookingUseCase useCase;
    @Autowired RoomRepository rooms;
    @Autowired BookingRepository bookings;

    private final UUID owner = UUID.randomUUID();
    private final RoomCode code = RoomCode.of(UUID.randomUUID().toString());
    private final LocalDateTime start = LocalDateTime.of(2026, 12, 18, 14, 0);
    private final TimeSlot slot = TimeSlot.of(start, start.plusHours(1));

    @BeforeEach
    void prepare() {
        rooms.save(BookingRoom.createRoom(RoomName.of("Atlas"), code));
        insertEmployee(owner, "Anna");
    }

    private CreateBookingParams request(int offsetMinutes) {
        return new CreateBookingParams(code.getValue(), start.plusMinutes(offsetMinutes),
                start.plusMinutes(offsetMinutes + 60), owner);
    }

    @Test
    void rejectsOverlapAndAllowsAdjacentBooking() {
        var result = useCase.create(request(0));
        assertEquals("Atlas", booking(UUID.fromString(result.bookingId())).getString("roomName"));
        assertEquals(BookingError.ROOM_ALREADY_BOOKED,
                assertThrows(CodedException.class, () -> useCase.create(request(30))).getCode());
        useCase.create(request(60));
        assertPersisted(2);
    }

    @Test
    void rejectsMissingEmployee() {
        var params = new CreateBookingParams(code.getValue(), start, slot.getTo(), UUID.randomUUID());
        assertEquals(EmployeeError.EMPLOYEE_NOT_FOUND,
                assertThrows(CodedException.class, () -> useCase.create(params)).getCode());
        assertPersisted(0);
    }

    @Test
    void archiveInvalidatesPriorAvailability() {
        var prior = bookings.getAvailability(code, start.toLocalDate());
        rooms.changeArchived(code, true);
        assertEquals(RoomError.ROOM_ARCHIVED,
                assertThrows(CodedException.class, () -> useCase.create(request(0))).getCode());
        var booking = Booking.createBooking(prior.room(), slot, EmployeeId.of(owner));
        assertEquals(BookingError.SCHEDULE_CHANGED,
                assertThrows(CodedException.class, () -> bookings.add(booking, prior.version())).getCode());
        assertPersisted(0);
    }

    @Test
    void reusedCodeDoesNotMixSchedules() {
        var original = bookings.getAvailability(code, start.toLocalDate()).room();
        useCase.create(request(0));
        rooms.delete(code);
        var replacement = BookingRoom.createRoom(RoomName.of("Orion"), code);
        rooms.save(replacement);
        useCase.create(request(0));
        assertEquals(Set.of(original.getId().getValue(), replacement.getId().getValue()),
                Set.copyOf(roomBookings().stream().map(booking -> booking.get("roomId", UUID.class)).toList()));
        assertPersisted(2);
    }

    @Test
    void recreatedRoomCannotReuseOldVersion() {
        var prior = bookings.getAvailability(code, start.toLocalDate());
        rooms.delete(code);
        assertEquals(RoomError.ROOM_NOT_FOUND,
                assertThrows(CodedException.class, () -> useCase.create(request(0))).getCode());
        rooms.save(BookingRoom.createRoom(RoomName.of("Orion"), code));
        var booking = Booking.createBooking(prior.room(), slot, EmployeeId.of(owner));
        assertEquals(BookingError.SCHEDULE_CHANGED,
                assertThrows(CodedException.class, () -> bookings.add(booking, prior.version())).getCode());
        assertPersisted(0);
    }

    @Test
    void onlyOneConcurrentWriterCanCommitTheSameVersion() throws Exception {
        var barrier = new CyclicBarrier(2);
        Callable<String> attempt = () -> {
            var schedule = bookings.getAvailability(code, start.toLocalDate());
            assertTrue(schedule.isAvailable(slot));
            var booking = Booking.createBooking(schedule.room(), slot, EmployeeId.of(owner));
            barrier.await(5, TimeUnit.SECONDS);
            try {
                bookings.add(booking, schedule.version());
                return "created";
            } catch (CodedException e) {
                return e.getCode();
            }
        };
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(attempt);
            var second = executor.submit(attempt);
            assertEquals(Set.of("created", BookingError.SCHEDULE_CHANGED),
                    Set.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS)));
        }
        assertPersisted(1);
    }

    private List<Document> roomBookings() {
        return mongo.find(query(where("roomCode").is(code.getValue())), Document.class, "bookings");
    }

    private void assertPersisted(int count) {
        var ids = roomBookings().stream().map(booking -> booking.get("_id", UUID.class)).toList();
        assertEquals(count, ids.size());
        assertEquals(count, count("booking_outbox", where("bookingId").in(ids).and("eventType").is("BookingCreated")));
    }
}
