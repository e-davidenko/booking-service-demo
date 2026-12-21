package com.e.davidenko.bookingservice.adapter.repository.outbox;

import com.e.davidenko.bookingservice.boundary.repository.outbox.NotificationOutboxRepository;
import com.e.davidenko.bookingservice.shared.DomainEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

/**
 * Резервирует событие на минуту. При сбое удваивает задержку между попытками
 * от пяти секунд до часа. Токен защищает результат новой попытки от позднего
 * ответа предыдущего обработчика.
 */
@Repository
@RequiredArgsConstructor
public class NotificationOutboxRepositoryAdapter implements NotificationOutboxRepository {
    private final MongoTemplate mongo;
    private final OutboxPersistenceMapper mapper;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void append(UUID bookingId, List<DomainEvent> pending) {
        for (var event : pending) {
            mongo.insert(mapper.toDocument(bookingId, event));
        }
    }

    @Override
    public Optional<Delivery> claim() {
        var now = Instant.now();
        var token = UUID.randomUUID();
        var claimable = new Criteria().orOperator(
                where("status").is("PENDING").and("nextAttemptAt").lte(now),
                where("status").is("PROCESSING").and("lockedUntil").lte(now));
        var filter = query(where("eventType").is("BookingCreated").andOperator(claimable))
                .with(Sort.by("nextAttemptAt", "id"));
        var update = new Update().set("status", "PROCESSING").set("lockedUntil", now.plusSeconds(60))
                .set("lockToken", token).inc("attempts", 1);
        var event = mongo.findAndModify(filter, update, FindAndModifyOptions.options().returnNew(true),
                BookingOutboxDocument.class);
        return Optional.ofNullable(event)
                .map(document -> new Delivery(document.getId(), token, document.getPayload(), document.getAttempts()));
    }

    @Override
    public boolean complete(Delivery delivery) {
        var now = Instant.now();
        return finish(delivery, now, new Update().set("status", "PROCESSED")
                .set("processedAt", now).unset("lastError"));
    }

    @Override
    public boolean retry(Delivery delivery, String error) {
        var now = Instant.now();
        long delay = Math.min(3600, 5L << Math.min(10, delivery.attempt() - 1));
        return finish(delivery, now, new Update().set("status", "PENDING")
                .set("nextAttemptAt", now.plusSeconds(delay)).set("lastError", truncate(error)));
    }

    @Override
    public boolean recordIncident(Delivery delivery, String error) {
        var now = Instant.now();
        return finish(delivery, now, new Update().set("status", "INCIDENT")
                .set("incidentAt", now).set("lastError", truncate(error)));
    }

    private boolean finish(Delivery delivery, Instant now, Update update) {
        var filter = query(where("id").is(delivery.id()).and("lockToken").is(delivery.token())
                .and("lockedUntil").gt(now));
        return mongo.updateFirst(filter, update.unset("lockToken").unset("lockedUntil"),
                BookingOutboxDocument.class).getModifiedCount() == 1;
    }

    private static String truncate(String error) {
        return error.substring(0, Math.min(512, error.length()));
    }
}
