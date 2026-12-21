package com.e.davidenko.bookingservice.adapter.repository.room;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicUpdate;

import java.util.UUID;

/**
 * Версия строки служит также версией расписания. При изменении полей комнаты
 * её увеличивает Hibernate, при создании и отмене брони — {@link RoomJpaRepository}.
 */
@Entity
@Table(name = "rooms")
@DynamicUpdate
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RoomEntity {
    @Id
    private UUID id;

    @Column(nullable = false, unique = true, updatable = false)
    private String code;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private Boolean archived;

    @Version
    private Long version;

    RoomEntity(UUID id, String code, String name, Boolean archived) {
        this.id = id;
        this.code = code;
        update(name, archived);
    }

    void update(String name, Boolean archived) {
        this.name = name;
        this.archived = archived;
    }
}
