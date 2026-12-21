package com.e.davidenko.bookingservice.boundary.repository.room;

import com.e.davidenko.bookingservice.domain.entity.room.BookingRoom;
import com.e.davidenko.bookingservice.domain.entity.room.RoomCode;
import com.e.davidenko.bookingservice.domain.entity.room.RoomName;

public interface RoomRepository {
    void save(BookingRoom room);

    /** Физически удаляет комнату по коду. Сведения о ней в ранее созданных бронях сохраняются. */
    void delete(RoomCode code);

    void rename(RoomCode code, RoomName newName);

    void changeArchived(RoomCode code, Boolean archived);
}
