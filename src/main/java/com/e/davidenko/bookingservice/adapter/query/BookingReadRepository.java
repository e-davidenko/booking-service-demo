package com.e.davidenko.bookingservice.adapter.query;

import com.e.davidenko.bookingservice.adapter.repository.booking.BookingDocument;
import com.e.davidenko.bookingservice.boundary.model.booking.get.BookingView;
import com.e.davidenko.bookingservice.boundary.query.BookingQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

@Repository
@RequiredArgsConstructor
class BookingReadRepository implements BookingQuery {
    private final MongoTemplate mongo;

    @Override
    public List<BookingView> findByOwner(UUID ownerId) {
        return mongo.find(query(where("ownerId").is(ownerId)).with(Sort.by("startsAt", "id")), BookingDocument.class)
                .stream()
                .map(booking -> new BookingView(booking.getId(), booking.getRoomId(), booking.getRoomCode(),
                        booking.getRoomName(), booking.getStartsAt(), booking.getEndsAt(), booking.getStatus()))
                .toList();
    }
}
