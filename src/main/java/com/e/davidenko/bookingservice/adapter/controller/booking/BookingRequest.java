package com.e.davidenko.bookingservice.adapter.controller.booking;

import java.time.LocalDateTime;

public record BookingRequest(String roomCode, LocalDateTime from, LocalDateTime to) {}
