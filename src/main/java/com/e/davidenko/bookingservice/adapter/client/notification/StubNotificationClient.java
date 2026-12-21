package com.e.davidenko.bookingservice.adapter.client.notification;

import com.e.davidenko.bookingservice.boundary.client.notification.NotificationClient;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.UUID;
import java.util.random.RandomGenerator;

/** После паузы от 1 до 20 секунд имитирует сбой с вероятностью 30% на каждую попытку. */
@Slf4j
public class StubNotificationClient implements NotificationClient {
    private final RandomGenerator random;

    public StubNotificationClient() {
        this(RandomGenerator.getDefault());
    }

    public StubNotificationClient(RandomGenerator random) {
        this.random = random;
    }

    @Override
    public void send(UUID eventId, String payload) {
        int seconds = random.nextInt(1, 21);
        try {
            Thread.sleep(Duration.ofSeconds(seconds));
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Notification interrupted", interrupted);
        }
        if (random.nextInt(100) < 30) {
            throw new IllegalStateException("Simulated notification delivery failure");
        }
        log.info("Simulated notification {} in {} seconds", eventId, seconds);
    }
}
