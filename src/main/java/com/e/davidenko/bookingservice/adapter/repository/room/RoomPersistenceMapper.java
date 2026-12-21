package com.e.davidenko.bookingservice.adapter.repository.room;

import com.e.davidenko.bookingservice.domain.entity.room.BookingRoom;
import com.e.davidenko.bookingservice.domain.entity.room.RoomCode;
import com.e.davidenko.bookingservice.domain.entity.room.RoomId;
import com.e.davidenko.bookingservice.domain.entity.room.RoomName;
import org.springframework.stereotype.Component;

@Component
public class RoomPersistenceMapper {
    RoomDocument toEntity(BookingRoom room) {
        return new RoomDocument(room.getId().getValue(), room.getCode().getValue(), room.getName().getValue(), room.getArchived());
    }

    void updateEntity(BookingRoom room, RoomDocument entity) {
        entity.update(room.getName().getValue(), room.getArchived());
    }

    public BookingRoom toDomain(RoomDocument entity) {
        return BookingRoom.restore(RoomId.of(entity.getId()), RoomName.of(entity.getName()),
                RoomCode.of(entity.getCode()), entity.getArchived());
    }
}
