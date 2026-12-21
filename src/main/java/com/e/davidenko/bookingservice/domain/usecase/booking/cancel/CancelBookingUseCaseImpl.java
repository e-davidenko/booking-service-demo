package com.e.davidenko.bookingservice.domain.usecase.booking.cancel;

import com.e.davidenko.bookingservice.boundary.model.booking.cancel.CancelBookingParams;
import com.e.davidenko.bookingservice.boundary.repository.booking.BookingRepository;
import com.e.davidenko.bookingservice.boundary.usecase.CancelBookingUseCase;
import com.e.davidenko.bookingservice.domain.entity.booking.BookingError;
import com.e.davidenko.bookingservice.domain.entity.booking.BookingId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CancelBookingUseCaseImpl implements CancelBookingUseCase {
    private final BookingRepository bookings;

    @Override
    public void cancel(CancelBookingParams params) {
        var id = BookingId.of(params.bookingId());
        var booking = bookings.findById(id)
                .orElseThrow(() -> BookingError.bookingNotFound(id.getValue()));
        if (booking.cancel()) {
            bookings.cancel(booking);
        }
    }
}
