package com.e.davidenko.bookingservice.adapter.repository.booking;

import com.e.davidenko.bookingservice.adapter.repository.room.RoomDocument;
import com.e.davidenko.bookingservice.adapter.repository.room.RoomMongoRepository;
import com.e.davidenko.bookingservice.adapter.repository.room.RoomPersistenceMapper;
import com.e.davidenko.bookingservice.boundary.repository.booking.BookingRepository;
import com.e.davidenko.bookingservice.boundary.repository.outbox.NotificationOutboxRepository;
import com.e.davidenko.bookingservice.domain.entity.booking.*;
import com.e.davidenko.bookingservice.domain.entity.room.RoomAvailability;
import com.e.davidenko.bookingservice.domain.entity.room.RoomCode;
import com.e.davidenko.bookingservice.domain.entity.room.RoomError;
import com.e.davidenko.bookingservice.domain.entity.room.ScheduleVersion;
import com.mongodb.MongoException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.Optional;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

@Repository
@RequiredArgsConstructor
public class BookingRepositoryAdapter implements BookingRepository {
    private final RoomMongoRepository rooms;
    private final RoomPersistenceMapper roomMapper;
    private final MongoTemplate mongo;
    private final NotificationOutboxRepository outbox;
    private final BookingPersistenceMapper mapper;
    private final TransactionTemplate transaction;

    @Override
    public Optional<Booking> findById(BookingId id) {
        return Optional.ofNullable(mongo.findById(id.getValue(), BookingDocument.class)).map(mapper::toDomain);
    }

    @Override
    public void cancel(Booking booking) {
        if (booking.getStatus() != BookingStatus.CANCELLED) {
            throw new IllegalArgumentException("Expected a cancelled booking");
        }
        var id = booking.getId().getValue();
        var events = booking.pullDomainEvents();
        var joinsTransaction = TransactionSynchronizationManager.isActualTransactionActive();
        for (int attempt = 1; ; attempt++) {
            try {
                transaction.executeWithoutResult(_ -> {
                    var cancelled = mongo.updateFirst(query(where("id").is(id).and("status").is(BookingStatus.CONFIRMED)),
                            new Update().set("status", BookingStatus.CANCELLED), BookingDocument.class);
                    if (cancelled.getModifiedCount() == 1) {
                        mongo.updateFirst(query(where("id").is(booking.getRoom().getId().getValue())),
                                new Update().inc("version", 1), RoomDocument.class);
                        outbox.append(id, events);
                    }
                });
                return;
            } catch (RuntimeException failure) {
                if (joinsTransaction || attempt == 5 || !isTransientTransactionFailure(failure)) {
                    throw failure;
                }
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public RoomAvailability getAvailability(RoomCode code, LocalDate date) {
        var room = rooms.findByCode(code.getValue())
                .orElseThrow(() -> RoomError.roomNotFound(code.getValue()));
        var filter = query(where("roomId").is(room.getId()).and("status").is(BookingStatus.CONFIRMED)
                .and("startsAt").gte(date.atStartOfDay()).lt(date.plusDays(1).atStartOfDay()));
        filter.fields().include("startsAt").include("endsAt");
        var occupied = mongo.find(filter, BookingDocument.class).stream()
                .map(interval -> TimeSlot.of(interval.getStartsAt(), interval.getEndsAt()))
                .toList();
        return new RoomAvailability(roomMapper.toDomain(room), new ScheduleVersion(room.getVersion()), occupied);
    }

    @Override
    @Transactional
    public void add(Booking booking, ScheduleVersion expectedVersion) {
        var room = booking.getRoom();
        var filter = query(where("id").is(room.getId().getValue()).and("version").is(expectedVersion.value()));
        try {
            if (mongo.updateFirst(filter, new Update().inc("version", 1), RoomDocument.class).getModifiedCount() == 0) {
                throw BookingError.scheduleChanged(room.getCode().getValue());
            }
        } catch (RuntimeException failure) {
            for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
                if (cause instanceof MongoException mongoFailure && mongoFailure.getCode() == 112) {
                    throw BookingError.scheduleChanged(room.getCode().getValue());
                }
            }
            throw failure;
        }
        var document = mongo.insert(mapper.toDocument(booking));
        outbox.append(document.getId(), booking.pullDomainEvents());
    }

    private static boolean isTransientTransactionFailure(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof MongoException mongoFailure
                    && mongoFailure.hasErrorLabel(MongoException.TRANSIENT_TRANSACTION_ERROR_LABEL)) {
                return true;
            }
        }
        return false;
    }
}
