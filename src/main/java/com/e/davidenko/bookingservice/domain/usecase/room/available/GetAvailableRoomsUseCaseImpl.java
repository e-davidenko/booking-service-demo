package com.e.davidenko.bookingservice.domain.usecase.room.available;

import com.e.davidenko.bookingservice.boundary.model.room.available.GetAvailableRoomsParams;
import com.e.davidenko.bookingservice.boundary.model.room.available.GetAvailableRoomsResult;
import com.e.davidenko.bookingservice.boundary.query.RoomAvailabilityQuery;
import com.e.davidenko.bookingservice.boundary.usecase.GetAvailableRoomsUseCase;
import com.e.davidenko.bookingservice.domain.entity.booking.TimeSlot;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GetAvailableRoomsUseCaseImpl implements GetAvailableRoomsUseCase {
    private final RoomAvailabilityQuery query;

    @Override
    public GetAvailableRoomsResult get(GetAvailableRoomsParams params) {
        var slot = TimeSlot.of(params.from(), params.to());
        return new GetAvailableRoomsResult(query.findAvailable(slot.getFrom(), slot.getTo()));
    }
}
