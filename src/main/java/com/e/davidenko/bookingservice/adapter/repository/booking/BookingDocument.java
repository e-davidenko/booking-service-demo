package com.e.davidenko.bookingservice.adapter.repository.booking;

import com.e.davidenko.bookingservice.domain.entity.booking.BookingStatus;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Builder(access = AccessLevel.PACKAGE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
@Document("bookings")
public class BookingDocument {
    @Id
    private UUID id;

    private UUID roomId;

    private String roomCode;

    private String roomName;

    private LocalDateTime startsAt;

    private LocalDateTime endsAt;

    private UUID ownerId;

    private BookingStatus status;
}
