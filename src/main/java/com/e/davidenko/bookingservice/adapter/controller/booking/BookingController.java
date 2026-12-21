package com.e.davidenko.bookingservice.adapter.controller.booking;

import com.e.davidenko.bookingservice.boundary.model.booking.cancel.CancelBookingParams;
import com.e.davidenko.bookingservice.boundary.model.booking.create.CreateBookingParams;
import com.e.davidenko.bookingservice.boundary.model.booking.create.CreateBookingResult;
import com.e.davidenko.bookingservice.boundary.model.booking.get.GetMyBookingsParams;
import com.e.davidenko.bookingservice.boundary.model.booking.get.GetMyBookingsResult;
import com.e.davidenko.bookingservice.boundary.model.room.available.GetAvailableRoomsParams;
import com.e.davidenko.bookingservice.boundary.model.room.available.GetAvailableRoomsResult;
import com.e.davidenko.bookingservice.boundary.usecase.CancelBookingUseCase;
import com.e.davidenko.bookingservice.boundary.usecase.CreateBookingUseCase;
import com.e.davidenko.bookingservice.boundary.usecase.GetAvailableRoomsUseCase;
import com.e.davidenko.bookingservice.boundary.usecase.GetMyBookingsUseCase;
import com.e.davidenko.bookingservice.domain.entity.booking.BookingError;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.UUID;

/** В деморежиме все запросы выполняются от одного участника из R__demo_data.sql. */
@Profile("demo")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BookingController {
    private static final UUID PARTICIPANT = UUID.fromString("a1e00000-0000-4000-8000-000000000001");
    private final GetAvailableRoomsUseCase available;
    private final GetMyBookingsUseCase mine;
    private final CreateBookingUseCase create;
    private final CancelBookingUseCase cancel;


    @GetMapping("/rooms")
    public GetAvailableRoomsResult rooms(@RequestParam LocalDateTime from, @RequestParam LocalDateTime to) {
        return available.get(new GetAvailableRoomsParams(from, to));
    }

    @GetMapping("/bookings")
    public GetMyBookingsResult bookings() {
        return mine.get(new GetMyBookingsParams(PARTICIPANT));
    }

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    public CreateBookingResult create(@RequestBody BookingRequest request) {
        return create.create(new CreateBookingParams(request.roomCode(), request.from(), request.to(), PARTICIPANT));
    }

    @DeleteMapping("/bookings/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable UUID id) {
        if (bookings().bookings().stream().noneMatch(booking -> booking.bookingId().equals(id))) {
            throw BookingError.bookingNotFound(id);
        }
        cancel.cancel(new CancelBookingParams(id));
    }
}
