package com.e.davidenko.bookingservice.domain.usecase.booking.create;

import com.e.davidenko.bookingservice.boundary.model.booking.create.CreateBookingParams;
import com.e.davidenko.bookingservice.boundary.model.booking.create.CreateBookingResult;
import com.e.davidenko.bookingservice.boundary.repository.booking.BookingRepository;
import com.e.davidenko.bookingservice.boundary.repository.employee.EmployeeRepository;
import com.e.davidenko.bookingservice.boundary.usecase.CreateBookingUseCase;
import com.e.davidenko.bookingservice.domain.entity.booking.Booking;
import com.e.davidenko.bookingservice.domain.entity.booking.BookingError;
import com.e.davidenko.bookingservice.domain.entity.booking.TimeSlot;
import com.e.davidenko.bookingservice.domain.entity.employee.EmployeeError;
import com.e.davidenko.bookingservice.domain.entity.employee.EmployeeId;
import com.e.davidenko.bookingservice.domain.entity.room.RoomCode;
import com.e.davidenko.bookingservice.domain.entity.room.RoomError;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CreateBookingUseCaseImpl implements CreateBookingUseCase {
    private final BookingRepository bookingRepository;
    private final EmployeeRepository employeeRepository;

    @Override
    public CreateBookingResult create(CreateBookingParams params) {
        var code = RoomCode.of(params.roomCode());
        var owner = EmployeeId.of(params.employeeId());
        var slot = TimeSlot.of(params.from(), params.to());
        var availability = bookingRepository.getAvailability(code, slot.getFrom().toLocalDate());

        if (Boolean.TRUE.equals(availability.room().getArchived())) {
            throw RoomError.roomArchived(code.getValue());
        }
        if (!employeeRepository.exists(owner)) {
            throw EmployeeError.employeeNotFound(owner.getValue());
        }
        if (!availability.isAvailable(slot)) {
            throw BookingError.roomAlreadyBooked(code.getValue(), slot);
        }

        var booking = Booking.createBooking(availability.room(), slot, owner);
        bookingRepository.add(booking, availability.version());
        return new CreateBookingResult(booking.getId().getValue().toString());
    }
}
