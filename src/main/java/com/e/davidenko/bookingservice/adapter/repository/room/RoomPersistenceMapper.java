package com.e.davidenko.bookingservice.adapter.repository.room;

import com.e.davidenko.bookingservice.domain.entity.room.BookingRoom;
import com.e.davidenko.bookingservice.domain.entity.room.RoomCode;
import com.e.davidenko.bookingservice.domain.entity.room.RoomId;
import com.e.davidenko.bookingservice.domain.entity.room.RoomName;
import org.springframework.stereotype.Component;

@Component
public class RoomPersistenceMapper {
    RoomEntity toEntity(BookingRoom room) {
        return new RoomEntity(room.getId().getValue(), room.getCode().getValue(), room.getName().getValue(), room.getArchived());
    }

    void updateEntity(BookingRoom room, RoomEntity entity) {
        entity.update(room.getName().getValue(), room.getArchived());
    }

    public BookingRoom toDomain(RoomEntity entity) {
        return BookingRoom.restore(RoomId.of(entity.getId()), RoomName.of(entity.getName()),
                RoomCode.of(entity.getCode()), entity.getArchived());
    }
}
