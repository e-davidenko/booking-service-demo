package com.e.davidenko.bookingservice.domain.entity.booking;

import com.e.davidenko.bookingservice.domain.entity.room.*;
import lombok.Value;

/** Снимок комнаты на момент подтверждения сохраняется даже после её переименования или удаления. */
@Value
public class BookedRoom {
    RoomId id;
    RoomCode code;
    RoomName name;

    private BookedRoom(RoomId id, RoomCode code, RoomName name) {
        this.id = id;
        this.code = code;
        this.name = name;
    }

    public static BookedRoom of(RoomId id, RoomCode code, RoomName name) {
        if (id == null) {
            throw RoomError.roomIdRequired();
        }
        if (code == null) {
            throw RoomError.roomCodeRequired();
        }
        if (name == null) {
            throw RoomError.roomNameRequired();
        }
        return new BookedRoom(id, code, name);
    }

    public static BookedRoom from(BookingRoom room) {
        if (room == null) {
            throw RoomError.roomRequired();
        }
        return of(room.getId(), room.getCode(), room.getName());
    }
}
