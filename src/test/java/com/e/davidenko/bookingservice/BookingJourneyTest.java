package com.e.davidenko.bookingservice;

import com.e.davidenko.bookingservice.boundary.client.notification.NotificationClient;
import com.e.davidenko.bookingservice.boundary.model.booking.cancel.CancelBookingParams;
import com.e.davidenko.bookingservice.boundary.model.booking.create.CreateBookingParams;
import com.e.davidenko.bookingservice.boundary.model.booking.get.GetMyBookingsParams;
import com.e.davidenko.bookingservice.boundary.model.room.available.GetAvailableRoomsParams;
import com.e.davidenko.bookingservice.boundary.repository.room.RoomRepository;
import com.e.davidenko.bookingservice.boundary.usecase.CancelBookingUseCase;
import com.e.davidenko.bookingservice.boundary.usecase.CreateBookingUseCase;
import com.e.davidenko.bookingservice.boundary.usecase.GetAvailableRoomsUseCase;
import com.e.davidenko.bookingservice.boundary.usecase.GetMyBookingsUseCase;
import com.e.davidenko.bookingservice.domain.entity.booking.BookingStatus;
import com.e.davidenko.bookingservice.domain.entity.room.BookingRoom;
import com.e.davidenko.bookingservice.domain.entity.room.RoomCode;
import com.e.davidenko.bookingservice.domain.entity.room.RoomName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.mongodb.database=journey",
        "booking.notifications.enabled=true",
        "booking.notifications.poll-delay-ms=100"
})
@DirtiesContext
class BookingJourneyTest extends MongoIntegrationTest {
    @MockitoBean NotificationClient client;
    @Autowired RoomRepository rooms;
    @Autowired GetAvailableRoomsUseCase available;
    @Autowired CreateBookingUseCase create;
    @Autowired GetMyBookingsUseCase mine;
    @Autowired CancelBookingUseCase cancel;

    @Test
    void bookingCanBeViewedAndCancelledWithAsyncNotification() {
        var owner = UUID.randomUUID();
        insertEmployee(owner, "Anna");
        rooms.save(BookingRoom.createRoom(RoomName.of("Atlas"), RoomCode.of("A1")));
        var start = LocalDateTime.of(2026, 12, 18, 14, 0);
        var interval = new GetAvailableRoomsParams(start, start.plusHours(1));
        var selected = available.get(interval).rooms().getFirst();
        var user = new GetMyBookingsParams(owner);
        var result = create.create(new CreateBookingParams(selected.code(), interval.from(), interval.to(), owner));
        var id = UUID.fromString(result.bookingId());

        var confirmed = mine.get(user).bookings().getFirst();
        assertEquals(id, confirmed.bookingId());
        assertEquals(BookingStatus.CONFIRMED, confirmed.status());
        assertTrue(available.get(interval).rooms().isEmpty());

        cancel.cancel(new CancelBookingParams(id));
        cancel.cancel(new CancelBookingParams(id));
        assertEquals(BookingStatus.CANCELLED, mine.get(user).bookings().getFirst().status());
        assertEquals(selected, available.get(interval).rooms().getFirst());

        await().atMost(5, TimeUnit.SECONDS).untilAsserted(() ->
                assertEquals("PROCESSED", event(eventOf(id, "BookingCreated")).getString("status")));
    }
}
