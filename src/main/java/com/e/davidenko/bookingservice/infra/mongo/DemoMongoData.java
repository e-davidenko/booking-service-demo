package com.e.davidenko.bookingservice.infra.mongo;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

@Profile("demo")
@Component
@RequiredArgsConstructor
class DemoMongoData implements ApplicationRunner {
    private final MongoTemplate mongo;

    @Override
    public void run(ApplicationArguments args) {
        var employee = UUID.fromString("a1e00000-0000-4000-8000-000000000001");
        mongo.upsert(query(where("_id").is(employee)),
                new Update().setOnInsert("name", "Алексей Морозов"), "employees");

        var codes = List.of("A-101", "A-102", "B-201", "B-202", "C-301", "C-302");
        var names = List.of("Олива", "Терракота", "Атлантика", "Лимон", "Орех", "Лаванда");
        for (int i = 0; i < codes.size(); i++) {
            var id = UUID.fromString("ca000000-0000-4000-8000-00000000000" + (i + 1));
            mongo.upsert(query(where("code").is(codes.get(i))),
                    new Update().setOnInsert("_id", id).setOnInsert("name", names.get(i))
                            .setOnInsert("archived", false).setOnInsert("version", 0L), "rooms");
        }
    }
}
