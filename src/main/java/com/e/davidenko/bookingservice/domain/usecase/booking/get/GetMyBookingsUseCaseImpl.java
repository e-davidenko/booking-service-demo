package com.e.davidenko.bookingservice.domain.usecase.booking.get;

import com.e.davidenko.bookingservice.boundary.model.booking.get.GetMyBookingsParams;
import com.e.davidenko.bookingservice.boundary.model.booking.get.GetMyBookingsResult;
import com.e.davidenko.bookingservice.boundary.query.BookingQuery;
import com.e.davidenko.bookingservice.boundary.usecase.GetMyBookingsUseCase;
import com.e.davidenko.bookingservice.domain.entity.employee.EmployeeId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GetMyBookingsUseCaseImpl implements GetMyBookingsUseCase {
    private final BookingQuery query;

    @Override
    public GetMyBookingsResult get(GetMyBookingsParams params) {
        return new GetMyBookingsResult(query.findByOwner(EmployeeId.of(params.employeeId()).getValue()));
    }
}
