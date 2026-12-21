package com.e.davidenko.bookingservice;

import org.bson.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.mongodb.MongoDBContainer;

import java.util.UUID;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

abstract class MongoIntegrationTest {
    @Autowired MongoTemplate mongo;

    @DynamicPropertySource
    static void mongoProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.mongodb.uri", () -> Container.INSTANCE.getReplicaSetUrl("booking"));
    }

    private static class Container {
        private static final MongoDBContainer INSTANCE = new MongoDBContainer("mongo:8.0").withReplicaSet();

        static {
            INSTANCE.start();
        }
    }

    void insertEmployee(UUID id, String name) {
        mongo.insert(new Document("_id", id).append("name", name), "employees");
    }

    Document document(String collection, Criteria filter) {
        return mongo.findOne(query(filter), Document.class, collection);
    }

    Document booking(UUID id) {
        return document("bookings", where("_id").is(id));
    }

    Criteria eventOf(UUID bookingId, String eventType) {
        return where("bookingId").is(bookingId).and("eventType").is(eventType);
    }

    Document event(Criteria filter) {
        return document("booking_outbox", filter);
    }

    long count(String collection, Criteria filter) {
        return mongo.count(query(filter), collection);
    }

    void updateEvent(Criteria filter, Update update) {
        mongo.updateFirst(query(filter), update, "booking_outbox");
    }
}
