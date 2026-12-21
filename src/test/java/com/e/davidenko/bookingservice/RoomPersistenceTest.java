package com.e.davidenko.bookingservice;

import com.e.davidenko.bookingservice.boundary.repository.room.RoomRepository;
import com.e.davidenko.bookingservice.domain.entity.room.BookingRoom;
import com.e.davidenko.bookingservice.domain.entity.room.RoomCode;
import com.e.davidenko.bookingservice.domain.entity.room.RoomError;
import com.e.davidenko.bookingservice.domain.entity.room.RoomName;
import com.e.davidenko.bookingservice.shared.CodedException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.data.mongodb.core.query.Criteria.where;

@SpringBootTest
class RoomPersistenceTest extends MongoIntegrationTest {
    @Autowired RoomRepository rooms;

    private final RoomCode code = RoomCode.of(UUID.randomUUID().toString());
    private final BookingRoom room = BookingRoom.createRoom(RoomName.of("Atlas"), code);

    @Test
    void savesUpdatesAndDeletesByCode() {
        rooms.save(room);
        assertRoom("Atlas", false);
        room.renameTo(RoomName.of("Vega"));
        room.changeArchived(true);
        rooms.save(room);
        assertRoom("Vega", true);
        rooms.delete(code);
        assertEquals(0, count("rooms", where("code").is(code.getValue())));
    }

    @Test
    void updatesNameAndArchiveStatusIndependently() {
        rooms.save(room);
        rooms.changeArchived(code, true);
        assertRoom("Atlas", true);
        rooms.rename(code, RoomName.of("Orion"));
        assertRoom("Orion", true);
        rooms.changeArchived(code, false);
        assertRoom("Orion", false);
    }

    @Test
    void rejectsInvalidChangesWithoutModifyingRoom() {
        rooms.save(room);
        assertEquals(RoomError.ROOM_ARCHIVED_REQUIRED,
                assertThrows(CodedException.class, () -> rooms.changeArchived(code, null)).getCode());
        assertEquals(RoomError.ROOM_NAME_REQUIRED,
                assertThrows(CodedException.class, () -> rooms.rename(code, null)).getCode());
        assertRoom("Atlas", false);
    }

    @Test
    void rejectsChangesToMissingRoom() {
        assertEquals(RoomError.ROOM_NOT_FOUND,
                assertThrows(CodedException.class, () -> rooms.rename(code, RoomName.of("Vega"))).getCode());
        assertEquals(RoomError.ROOM_NOT_FOUND,
                assertThrows(CodedException.class, () -> rooms.changeArchived(code, true)).getCode());
        assertEquals(RoomError.ROOM_NOT_FOUND,
                assertThrows(CodedException.class, () -> rooms.delete(code)).getCode());
    }

    private void assertRoom(String name, boolean archived) {
        var row = document("rooms", where("code").is(code.getValue()));
        assertEquals(name, row.get("name"));
        assertEquals(archived, row.get("archived"));
    }
}
