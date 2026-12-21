package com.e.davidenko.bookingservice.boundary.usecase;

import com.e.davidenko.bookingservice.boundary.model.booking.get.GetMyBookingsParams;
import com.e.davidenko.bookingservice.boundary.model.booking.get.GetMyBookingsResult;

public interface GetMyBookingsUseCase {
    /**
     * Возвращает все брони участника, включая отменённые, по возрастанию времени начала.
     * При совпадении времени порядок определяется идентификатором брони.
     */
    GetMyBookingsResult get(GetMyBookingsParams params);
}
