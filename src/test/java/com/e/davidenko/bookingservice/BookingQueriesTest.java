package com.e.davidenko.bookingservice;

import com.e.davidenko.bookingservice.boundary.model.booking.get.BookingView;
import com.e.davidenko.bookingservice.boundary.model.booking.get.GetMyBookingsParams;
import com.e.davidenko.bookingservice.boundary.model.room.available.GetAvailableRoomsParams;
import com.e.davidenko.bookingservice.boundary.model.room.available.RoomView;
import com.e.davidenko.bookingservice.boundary.usecase.GetAvailableRoomsUseCase;
import com.e.davidenko.bookingservice.boundary.usecase.GetMyBookingsUseCase;
import com.e.davidenko.bookingservice.domain.entity.booking.BookingStatus;
import com.e.davidenko.bookingservice.shared.CodedException;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class BookingQueriesTest extends MongoIntegrationTest {
    @Autowired GetMyBookingsUseCase myBookings;
    @Autowired GetAvailableRoomsUseCase availableRooms;

    private final String prefix = UUID.randomUUID().toString();
    private final LocalDateTime start = LocalDateTime.of(2026, 12, 18, 14, 0);

    @Test
    void listsOnlyOwnersBookingsInStartOrderIncludingCancelledOnes() {
        var owner = employee();
        var room = room("Atlas", false);
        var later = booking(owner, room, 60, BookingStatus.CONFIRMED);
        var earlier = booking(owner, room, 0, BookingStatus.CANCELLED);
        booking(employee(), room, 0, BookingStatus.CONFIRMED);

        var result = myBookings.get(new GetMyBookingsParams(owner));

        assertEquals(List.of(earlier, later), result.bookings());
        assertTrue(myBookings.get(new GetMyBookingsParams(employee())).bookings().isEmpty());
    }

    @Test
    void excludesArchivedAndOverlappingRoomsButAllowsCancelledAndAdjacentBookings() {
        var owner = employee();
        var free = room("A", false);
        var adjacent = room("B", false);
        var cancelled = room("C", false);
        room("D", true);
        booking(owner, adjacent, -60, BookingStatus.CONFIRMED);
        booking(owner, adjacent, 60, BookingStatus.CONFIRMED);
        booking(owner, cancelled, 0, BookingStatus.CANCELLED);
        booking(owner, room("E", false), -30, BookingStatus.CONFIRMED);
        booking(owner, room("F", false), 30, BookingStatus.CONFIRMED);
        booking(owner, room("G", false), 0, BookingStatus.CONFIRMED);

        var result = availableRooms.get(new GetAvailableRoomsParams(start, start.plusHours(1)));

        assertEquals(List.of(free, adjacent, cancelled), result.rooms().stream()
                .filter(r -> r.code().startsWith(prefix)).toList());
    }

    @Test
    void validatesQueryInputs() {
        assertThrows(CodedException.class, () -> myBookings.get(new GetMyBookingsParams(null)));
        assertThrows(CodedException.class, () -> availableRooms.get(new GetAvailableRoomsParams(start, start)));
    }

    private UUID employee() {
        var id = UUID.randomUUID();
        insertEmployee(id, "Anna");
        return id;
    }

    private RoomView room(String name, boolean archived) {
        var room = new RoomView(UUID.randomUUID(), prefix + name, name);
        mongo.insert(new Document("_id", room.roomId()).append("code", room.code()).append("name", room.name())
                .append("archived", archived).append("version", 0L), "rooms");
        return room;
    }

    private BookingView booking(UUID owner, RoomView room, int offset, BookingStatus status) {
        var from = start.plusMinutes(offset);
        var booking = new BookingView(UUID.randomUUID(), room.roomId(), room.code(), room.name(),
                from, from.plusHours(1), status);
        mongo.insert(new Document("_id", booking.bookingId()).append("roomId", room.roomId())
                .append("roomCode", room.code()).append("roomName", room.name()).append("ownerId", owner)
                .append("startsAt", mongo.getConverter().convertToMongoType(booking.from()))
                .append("endsAt", mongo.getConverter().convertToMongoType(booking.to()))
                .append("status", status.name()), "bookings");
        return booking;
    }
}
