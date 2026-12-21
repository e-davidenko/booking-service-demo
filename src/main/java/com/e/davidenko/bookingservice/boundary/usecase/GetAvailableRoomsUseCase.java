package com.e.davidenko.bookingservice.boundary.usecase;

import com.e.davidenko.bookingservice.boundary.model.room.available.GetAvailableRoomsParams;
import com.e.davidenko.bookingservice.boundary.model.room.available.GetAvailableRoomsResult;

public interface GetAvailableRoomsUseCase {
    /**
     * Возвращает неархивные комнаты, свободные на весь интервал, в порядке кода комнаты.
     * Поиск не резервирует время. При подтверждении доступность проверяется повторно.
     */
    GetAvailableRoomsResult get(GetAvailableRoomsParams params);
}
