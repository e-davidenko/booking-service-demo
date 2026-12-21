package com.e.davidenko.bookingservice.adapter.repository.room;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface RoomJpaRepository extends JpaRepository<RoomEntity, UUID> {
    Optional<RoomEntity> findByCode(String code);

    /**
     * При отмене инвалидирует ранее прочитанные расписания. Удалённая комната
     * даёт ноль обновлённых строк, что не препятствует отмене старой брони.
     */
    @Modifying(flushAutomatically = true)
    @Query("update RoomEntity r set r.version = r.version + 1 where r.id = :id")
    int incrementVersion(UUID id);

    /**
     * Перед сохранением брони атомарно сверяет и увеличивает версию комнаты.
     *
     * @return единица при успехе, ноль при несовпадении версии или отсутствии комнаты
     */
    @Modifying(flushAutomatically = true)
    @Query("""
            update RoomEntity r set r.version = r.version + 1
            where r.id = :id and r.version = :version
            """)
    int incrementVersion(UUID id, long version);
}
