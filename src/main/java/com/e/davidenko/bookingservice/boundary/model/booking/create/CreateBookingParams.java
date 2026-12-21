package com.e.davidenko.bookingservice.boundary.model.booking.create;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Запрос на бронирование. Сервис определяет название комнаты по её коду.
 *
 * @param roomCode код выбранной комнаты
 * @param from начало интервала включительно
 * @param to конец интервала в тот же календарный день (не включается)
 * @param employeeId идентификатор участника
 *
 * @author e-davidenko
 * @since 18.12.2026
 */
public record CreateBookingParams(
        String roomCode,
        LocalDateTime from,
        LocalDateTime to,
        UUID employeeId
) {
}
