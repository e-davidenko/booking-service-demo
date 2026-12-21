package com.e.davidenko.bookingservice.adapter.repository.booking;

import com.e.davidenko.bookingservice.domain.entity.booking.BookedRoom;
import com.e.davidenko.bookingservice.domain.entity.booking.Booking;
import com.e.davidenko.bookingservice.domain.entity.booking.BookingId;
import com.e.davidenko.bookingservice.domain.entity.booking.TimeSlot;
import com.e.davidenko.bookingservice.domain.entity.employee.EmployeeId;
import com.e.davidenko.bookingservice.domain.entity.room.RoomCode;
import com.e.davidenko.bookingservice.domain.entity.room.RoomId;
import com.e.davidenko.bookingservice.domain.entity.room.RoomName;
import org.springframework.stereotype.Component;

@Component
class BookingPersistenceMapper {

    BookingDocument toDocument(Booking booking) {
        return BookingDocument.builder()
                .id(booking.getId().getValue())
                .status(booking.getStatus())
                .roomId(booking.getRoom().getId().getValue())
                .roomCode(booking.getRoom().getCode().getValue())
                .roomName(booking.getRoom().getName().getValue())
                .startsAt(booking.getTimeSlot().getFrom())
                .endsAt(booking.getTimeSlot().getTo())
                .ownerId(booking.getOwner().getValue())
                .build();
    }

    /** Восстанавливает бронь из сохранённого снимка, даже если комната уже удалена. */
    Booking toDomain(BookingDocument entity) {
        var room = BookedRoom.of(RoomId.of(entity.getRoomId()), RoomCode.of(entity.getRoomCode()),
                RoomName.of(entity.getRoomName()));
        return Booking.restore(BookingId.of(entity.getId()), room,
                TimeSlot.of(entity.getStartsAt(), entity.getEndsAt()),
                EmployeeId.of(entity.getOwnerId()), entity.getStatus());
    }
}
