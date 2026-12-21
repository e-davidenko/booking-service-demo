package com.e.davidenko.bookingservice.adapter.query;

import com.e.davidenko.bookingservice.adapter.repository.booking.BookingEntity;
import com.e.davidenko.bookingservice.boundary.model.booking.get.BookingView;
import com.e.davidenko.bookingservice.boundary.query.BookingQuery;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

interface BookingReadRepository extends Repository<BookingEntity, UUID>, BookingQuery {
    @Override
    @Query("""
            select new com.e.davidenko.bookingservice.boundary.model.booking.get.BookingView(
                b.id, b.roomId, b.roomCode, b.roomName, b.startsAt, b.endsAt, b.status)
            from BookingEntity b
            where b.ownerId = :ownerId
            order by b.startsAt, b.id
            """)
    List<BookingView> findByOwner(UUID ownerId);
}
