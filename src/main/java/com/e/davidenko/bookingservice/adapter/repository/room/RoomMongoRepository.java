package com.e.davidenko.bookingservice.adapter.repository.room;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;
import java.util.UUID;

public interface RoomMongoRepository extends MongoRepository<RoomDocument, UUID> {
    Optional<RoomDocument> findByCode(String code);
}
