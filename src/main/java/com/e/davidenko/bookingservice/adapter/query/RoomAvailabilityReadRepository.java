package com.e.davidenko.bookingservice.adapter.query;

import com.e.davidenko.bookingservice.adapter.repository.room.RoomEntity;
import com.e.davidenko.bookingservice.boundary.model.room.available.RoomView;
import com.e.davidenko.bookingservice.boundary.query.RoomAvailabilityQuery;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

interface RoomAvailabilityReadRepository extends Repository<RoomEntity, UUID>, RoomAvailabilityQuery {
    @Override
    @Query("""
            select new com.e.davidenko.bookingservice.boundary.model.room.available.RoomView(r.id, r.code, r.name)
            from RoomEntity r
            where r.archived = false and not exists (
                select 1 from BookingEntity b
                where b.roomId = r.id and b.status = CONFIRMED
                  and b.startsAt < :requestedEnd and b.endsAt > :requestedStart
            )
            order by r.code
            """)
    List<RoomView> findAvailable(LocalDateTime requestedStart, LocalDateTime requestedEnd);
}
