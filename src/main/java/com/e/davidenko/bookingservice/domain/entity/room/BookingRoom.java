package com.e.davidenko.bookingservice.domain.entity.room;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;

/**
 * Переговорная с постоянным {@link RoomId}. После удаления код можно использовать
 * повторно, при этом новая комната получает собственный идентификатор и расписание.
 */
@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public final class BookingRoom {
    @EqualsAndHashCode.Include
    private final RoomId id;
    private RoomName name;
    private final RoomCode code;
    private Boolean archived;

    public static BookingRoom createRoom(RoomName name, RoomCode code) {
        return restore(RoomId.newId(), name, code, false);
    }

    public static BookingRoom restore(RoomId id, RoomName name, RoomCode code, Boolean archived) {
        if (id == null) {
            throw RoomError.roomIdRequired();
        }
        requireName(name);
        if (code == null) {
            throw RoomError.roomCodeRequired();
        }
        if (archived == null) {
            throw RoomError.roomArchivedRequired();
        }
        return new BookingRoom(id, name, code, archived);
    }

    public void changeArchived(Boolean archived) {
        if (archived == null) {
            throw RoomError.roomArchivedRequired();
        }
        this.archived = archived;
    }

    public void renameTo(RoomName newName) {
        requireName(newName);
        name = newName;
    }

    private static void requireName(RoomName name) {
        if (name == null) {
            throw RoomError.roomNameRequired();
        }
    }
}
