package com.e.davidenko.bookingservice.adapter.repository.room;

import com.e.davidenko.bookingservice.boundary.repository.room.RoomRepository;
import com.e.davidenko.bookingservice.domain.entity.room.BookingRoom;
import com.e.davidenko.bookingservice.domain.entity.room.RoomCode;
import com.e.davidenko.bookingservice.domain.entity.room.RoomError;
import com.e.davidenko.bookingservice.domain.entity.room.RoomName;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
@RequiredArgsConstructor
public class RoomRepositoryAdapter implements RoomRepository {
    private final RoomJpaRepository rooms;
    private final RoomPersistenceMapper mapper;

    @Override
    public void save(BookingRoom room) {
        if (room == null) {
            throw RoomError.roomRequired();
        }
        rooms.findById(room.getId().getValue()).ifPresentOrElse(
                entity -> mapper.updateEntity(room, entity),
                () -> rooms.save(mapper.toEntity(room)));
    }

    @Override
    public void delete(RoomCode code) {
        rooms.delete(requireRoom(code));
    }

    @Override
    public void rename(RoomCode code, RoomName newName) {
        var entity = requireRoom(code);
        var room = mapper.toDomain(entity);
        room.renameTo(newName);
        mapper.updateEntity(room, entity);
    }

    @Override
    public void changeArchived(RoomCode code, Boolean archived) {
        var entity = requireRoom(code);
        var room = mapper.toDomain(entity);
        room.changeArchived(archived);
        mapper.updateEntity(room, entity);
    }

    private RoomEntity requireRoom(RoomCode code) {
        if (code == null) {
            throw RoomError.roomCodeRequired();
        }
        return rooms.findByCode(code.getValue())
                .orElseThrow(() -> RoomError.roomNotFound(code.getValue()));
    }
}
