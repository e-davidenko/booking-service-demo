package com.e.davidenko.bookingservice.adapter.repository.room;

import com.e.davidenko.bookingservice.boundary.repository.room.RoomRepository;
import com.e.davidenko.bookingservice.domain.entity.room.BookingRoom;
import com.e.davidenko.bookingservice.domain.entity.room.RoomCode;
import com.e.davidenko.bookingservice.domain.entity.room.RoomError;
import com.e.davidenko.bookingservice.domain.entity.room.RoomName;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class RoomRepositoryAdapter implements RoomRepository {
    private final RoomMongoRepository rooms;
    private final RoomPersistenceMapper mapper;

    @Override
    public void save(BookingRoom room) {
        if (room == null) {
            throw RoomError.roomRequired();
        }
        rooms.findById(room.getId().getValue()).ifPresentOrElse(
                entity -> update(room, entity),
                () -> rooms.save(mapper.toEntity(room)));
    }

    @Override
    public void delete(RoomCode code) {
        rooms.deleteById(requireRoom(code).getId());
    }

    @Override
    public void rename(RoomCode code, RoomName newName) {
        var entity = requireRoom(code);
        var room = mapper.toDomain(entity);
        room.renameTo(newName);
        update(room, entity);
    }

    @Override
    public void changeArchived(RoomCode code, Boolean archived) {
        var entity = requireRoom(code);
        var room = mapper.toDomain(entity);
        room.changeArchived(archived);
        update(room, entity);
    }

    private void update(BookingRoom room, RoomDocument entity) {
        if (!entity.getName().equals(room.getName().getValue()) || !entity.getArchived().equals(room.getArchived())) {
            mapper.updateEntity(room, entity);
            rooms.save(entity);
        }
    }

    private RoomDocument requireRoom(RoomCode code) {
        if (code == null) {
            throw RoomError.roomCodeRequired();
        }
        return rooms.findByCode(code.getValue())
                .orElseThrow(() -> RoomError.roomNotFound(code.getValue()));
    }
}
