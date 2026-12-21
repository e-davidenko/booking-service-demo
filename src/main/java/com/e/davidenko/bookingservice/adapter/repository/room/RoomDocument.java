package com.e.davidenko.bookingservice.adapter.repository.room;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Version;

import java.util.UUID;

@Document("rooms")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RoomDocument {
    @Id
    private UUID id;

    private String code;

    private String name;

    private Boolean archived;

    @Version
    private Long version;

    RoomDocument(UUID id, String code, String name, Boolean archived) {
        this.id = id;
        this.code = code;
        update(name, archived);
    }

    void update(String name, Boolean archived) {
        this.name = name;
        this.archived = archived;
    }
}
