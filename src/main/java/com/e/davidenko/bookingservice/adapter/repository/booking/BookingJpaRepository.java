package com.e.davidenko.bookingservice.adapter.repository.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

interface BookingJpaRepository extends JpaRepository<BookingEntity, UUID> {
    /** Только транзакция, изменившая статус, должна записать событие отмены. */
    @Modifying(flushAutomatically = true)
    @Query("""
            update BookingEntity b set b.status = CANCELLED
            where b.id = :id and b.status = CONFIRMED
            """)
    int cancelConfirmed(UUID id);

    interface Interval {
        LocalDateTime getStartsAt();
        LocalDateTime getEndsAt();
    }

    @Query("""
            select b.startsAt as startsAt, b.endsAt as endsAt from BookingEntity b
            where b.roomId = :roomId and b.status = CONFIRMED
              and b.startsAt >= :start and b.startsAt < :end
            """)
    List<Interval> findIntervals(UUID roomId, LocalDateTime start, LocalDateTime end);
}
