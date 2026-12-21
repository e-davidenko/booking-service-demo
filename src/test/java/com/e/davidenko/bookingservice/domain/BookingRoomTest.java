package com.e.davidenko.bookingservice.domain;

import com.e.davidenko.bookingservice.domain.entity.room.BookingRoom;
import com.e.davidenko.bookingservice.domain.entity.room.RoomCode;
import com.e.davidenko.bookingservice.domain.entity.room.RoomError;
import com.e.davidenko.bookingservice.domain.entity.room.RoomName;
import com.e.davidenko.bookingservice.shared.CodedException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class BookingRoomTest {
    @Test
    void archivesAndRestoresRoom() {
        var room = BookingRoom.createRoom(RoomName.of("Atlas"), RoomCode.of("A1"));
        assertFalse(room.getArchived());

        room.changeArchived(true);
        assertTrue(room.getArchived());
        assertEquals(RoomError.ROOM_ARCHIVED_REQUIRED,
                assertThrows(CodedException.class, () -> room.changeArchived(null)).getCode());
        assertTrue(room.getArchived());

        room.changeArchived(false);
        assertFalse(room.getArchived());
    }

    @Test
    void identifiesRoomById() {
        var room = BookingRoom.createRoom(RoomName.of("Atlas"), RoomCode.of("A1"));
        var renamed = BookingRoom.restore(room.getId(), RoomName.of("Orion"), room.getCode(), false);

        assertEquals(RoomName.of("Atlas"), room.getName());
        assertEquals(RoomCode.of("A1"), room.getCode());
        assertEquals(room, renamed);
        assertEquals(room.hashCode(), renamed.hashCode());
        assertNotEquals(room, BookingRoom.createRoom(room.getName(), room.getCode()));
    }

    @Test
    void renamesRoomWithoutChangingIdentity() {
        var room = BookingRoom.createRoom(RoomName.of("Atlas"), RoomCode.of("A1"));
        room.renameTo(RoomName.of("Orion"));
        assertEquals(RoomName.of("Orion"), room.getName());
        assertEquals(RoomCode.of("A1"), room.getCode());
    }

    @Test
    void keepsCurrentNameAfterInvalidRename() {
        var room = BookingRoom.createRoom(RoomName.of("Atlas"), RoomCode.of("A1"));
        assertEquals(RoomError.ROOM_NAME_REQUIRED,
                assertThrows(CodedException.class, () -> room.renameTo(null)).getCode());
        assertEquals(RoomName.of("Atlas"), room.getName());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "\t"})
    void rejectsMissingOrBlankValues(String value) {
        assertEquals(RoomError.ROOM_NAME_REQUIRED,
                assertThrows(CodedException.class, () -> RoomName.of(value)).getCode());
        assertEquals(RoomError.ROOM_CODE_REQUIRED,
                assertThrows(CodedException.class, () -> RoomCode.of(value)).getCode());
    }

    @Test
    void requiresBothValueObjects() {
        assertEquals(RoomError.ROOM_NAME_REQUIRED,
                assertThrows(CodedException.class, () -> BookingRoom.createRoom(null, RoomCode.of("A1"))).getCode());
        assertEquals(RoomError.ROOM_CODE_REQUIRED,
                assertThrows(CodedException.class, () -> BookingRoom.createRoom(RoomName.of("Atlas"), null)).getCode());
    }
}
