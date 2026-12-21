package com.e.davidenko.bookingservice.adapter.query;

import com.e.davidenko.bookingservice.adapter.repository.booking.BookingDocument;
import com.e.davidenko.bookingservice.adapter.repository.room.RoomDocument;
import com.e.davidenko.bookingservice.boundary.model.room.available.RoomView;
import com.e.davidenko.bookingservice.boundary.query.RoomAvailabilityQuery;
import com.e.davidenko.bookingservice.domain.entity.booking.BookingStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

@Repository
@RequiredArgsConstructor
class RoomAvailabilityReadRepository implements RoomAvailabilityQuery {
    private final MongoTemplate mongo;

    @Override
    @Transactional(readOnly = true)
    public List<RoomView> findAvailable(LocalDateTime requestedStart, LocalDateTime requestedEnd) {
        var overlapping = query(where("status").is(BookingStatus.CONFIRMED)
                .and("startsAt").lt(requestedEnd).and("endsAt").gt(requestedStart));
        // Читаем курсором в той же транзакции: distinct в MongoDB ограничен одним BSON-ответом.
        overlapping.fields().include("roomId").exclude("id");
        try (var bookings = mongo.stream(overlapping, BookingDocument.class)) {
            var occupied = bookings.map(BookingDocument::getRoomId).collect(Collectors.toSet());
            var rooms = query(where("archived").is(false)).with(Sort.by("code"));
            return mongo.find(rooms, RoomDocument.class).stream()
                    .filter(room -> !occupied.contains(room.getId()))
                    .map(room -> new RoomView(room.getId(), room.getCode(), room.getName()))
                    .toList();
        }
    }
}
