package com.e.davidenko.bookingservice.boundary.usecase;

import com.e.davidenko.bookingservice.boundary.model.booking.create.CreateBookingParams;
import com.e.davidenko.bookingservice.boundary.model.booking.create.CreateBookingResult;

/**
 * Подтверждение брони с проверкой доступности комнаты и существования сотрудника.
 *
 * @author e-davidenko
 * @since 18.12.2026
 */
public interface CreateBookingUseCase {
    /**
     * Сохраняет бронь и событие создания в одной транзакции. Доставка уведомления асинхронна.
     * При конфликте версии расписания повторная попытка требует новой проверки доступности.
     *
     * @throws com.e.davidenko.bookingservice.shared.CodedException если данные некорректны,
     *         комната или сотрудник не найдены, комната архивирована, время занято
     *         либо расписание изменилось после проверки
     */
    CreateBookingResult create(CreateBookingParams params);
}
