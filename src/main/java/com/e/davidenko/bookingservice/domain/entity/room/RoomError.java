package com.e.davidenko.bookingservice.domain.entity.room;

import com.e.davidenko.bookingservice.shared.CodedException;

public final class RoomError {
    public static final String ROOM_REQUIRED = "a11f1154-003";
    public static final String ROOM_NAME_REQUIRED = "a11f1154-004";
    public static final String ROOM_CODE_REQUIRED = "a11f1154-005";
    public static final String ROOM_ARCHIVED_REQUIRED = "a11f1154-012";
    public static final String ROOM_NOT_FOUND = "a11f1154-013";
    public static final String ROOM_ARCHIVED = "a11f1154-014";
    public static final String ROOM_ID_REQUIRED = "a11f1154-018";

    private RoomError() {
    }

    public static CodedException roomIdRequired() {
        return new CodedException(ROOM_ID_REQUIRED, "Room ID is required");
    }

    public static CodedException roomArchived(String code) {
        return new CodedException(ROOM_ARCHIVED, "Room is archived (code=%s)".formatted(code));
    }

    public static CodedException roomNotFound(String code) {
        return new CodedException(ROOM_NOT_FOUND, "Room not found (code=%s)".formatted(code));
    }

    public static CodedException roomRequired() {
        return new CodedException(ROOM_REQUIRED, "Room is required");
    }

    public static CodedException roomNameRequired() {
        return new CodedException(ROOM_NAME_REQUIRED, "Room name is required");
    }

    public static CodedException roomArchivedRequired() {
        return new CodedException(ROOM_ARCHIVED_REQUIRED, "Room archive status is required");
    }

    public static CodedException roomCodeRequired() {
        return new CodedException(ROOM_CODE_REQUIRED, "Room code is required");
    }
}
