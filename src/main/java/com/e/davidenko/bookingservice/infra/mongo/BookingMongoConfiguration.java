package com.e.davidenko.bookingservice.infra.mongo;

import com.e.davidenko.bookingservice.adapter.repository.booking.BookingDocument;
import com.e.davidenko.bookingservice.adapter.repository.outbox.BookingOutboxDocument;
import com.e.davidenko.bookingservice.adapter.repository.room.RoomDocument;
import com.mongodb.ReadConcern;
import com.mongodb.TransactionOptions;
import com.mongodb.WriteConcern;
import org.bson.types.Decimal128;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.MongoTransactionManager;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.convert.MongoCustomConversions;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.springframework.data.domain.Sort.Direction.ASC;
import static org.springframework.data.domain.Sort.Direction.DESC;

@Configuration
class BookingMongoConfiguration {

    @Bean
    MongoTransactionManager transactionManager(MongoDatabaseFactory databaseFactory) {
        return new MongoTransactionManager(databaseFactory, TransactionOptions.builder()
                .readConcern(ReadConcern.SNAPSHOT)
                .writeConcern(WriteConcern.MAJORITY)
                .build());
    }

    @Bean
    TransactionTemplate transactionTemplate(MongoTransactionManager transactionManager) {
        return new TransactionTemplate(transactionManager);
    }

    @Bean
    MongoCustomConversions bookingTimeConversions() {
        return new MongoCustomConversions(List.of(WriteLocalTime.INSTANCE, ReadLocalTime.INSTANCE));
    }

    @Bean
    InitializingBean bookingIndexes(MongoTemplate mongo) {
        return () -> {
            mongo.indexOps(RoomDocument.class).createIndex(new Index().on("code", ASC).unique());
            mongo.indexOps(BookingDocument.class).createIndex(new Index().on("ownerId", ASC).on("startsAt", ASC).on("_id", ASC));
            mongo.indexOps(BookingDocument.class).createIndex(new Index().on("status", ASC).on("startsAt", ASC).on("endsAt", ASC));
            mongo.indexOps(BookingDocument.class).createIndex(new Index().on("roomId", ASC).on("status", ASC).on("startsAt", ASC));
            mongo.indexOps(BookingOutboxDocument.class).createIndex(new Index().on("eventType", ASC).on("status", ASC)
                    .on("nextAttemptAt", ASC).on("_id", ASC));
            mongo.indexOps(BookingOutboxDocument.class).createIndex(new Index().on("eventType", ASC).on("status", ASC)
                    .on("lockedUntil", ASC));
            mongo.indexOps(BookingOutboxDocument.class).createIndex(new Index().on("eventType", ASC).on("status", ASC)
                    .on("incidentAt", DESC).on("_id", DESC));
            mongo.indexOps(BookingOutboxDocument.class).createIndex(new Index().on("bookingId", ASC).on("eventType", ASC));
        };
    }

    // Десятичные секунды сохраняют порядок и наносекунды LocalDateTime без зависимости от зоны JVM.
    private enum WriteLocalTime implements Converter<LocalDateTime, Decimal128> {
        INSTANCE;

        @Override
        public Decimal128 convert(LocalDateTime value) {
            var seconds = BigDecimal.valueOf(value.toEpochSecond(ZoneOffset.UTC));
            return new Decimal128(seconds.add(BigDecimal.valueOf(value.getNano(), 9)));
        }
    }

    private enum ReadLocalTime implements Converter<Decimal128, LocalDateTime> {
        INSTANCE;

        @Override
        public LocalDateTime convert(Decimal128 value) {
            var timestamp = value.bigDecimalValue();
            var seconds = timestamp.setScale(0, RoundingMode.FLOOR);
            var nanos = timestamp.subtract(seconds).movePointRight(9).intValueExact();
            return LocalDateTime.ofEpochSecond(seconds.longValueExact(), nanos, ZoneOffset.UTC);
        }
    }
}
