package com.e.davidenko.bookingservice.boundary.usecase;

import com.e.davidenko.bookingservice.boundary.model.booking.cancel.CancelBookingParams;

public interface CancelBookingUseCase {
    /**
     * Освобождает интервал. Повторная отмена той же брони завершается успешно
     * без дополнительного события и изменения версии расписания.
     *
     * @throws com.e.davidenko.bookingservice.shared.CodedException если идентификатор не задан или бронь не найдена
     */
    void cancel(CancelBookingParams params);
}
