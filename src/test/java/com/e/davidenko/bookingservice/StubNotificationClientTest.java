package com.e.davidenko.bookingservice;

import com.e.davidenko.bookingservice.adapter.client.notification.StubNotificationClient;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.random.RandomGenerator;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StubNotificationClientTest {
    @Test
    void failsForDrawsBelowThirtyAndSucceedsAtThirty() {
        var random = mock(RandomGenerator.class);
        when(random.nextInt(1, 21)).thenReturn(1);
        when(random.nextInt(100)).thenReturn(29, 30);
        var client = new StubNotificationClient(random);
        var id = UUID.randomUUID();

        assertThrows(IllegalStateException.class, () -> client.send(id, "{}"));
        assertDoesNotThrow(() -> client.send(id, "{}"));
    }

    @Test
    void interruptionDoesNotCountAsSuccessfulDelivery() {
        var client = new StubNotificationClient();
        var id = UUID.randomUUID();
        try {
            Thread.currentThread().interrupt();
            var error = assertThrows(IllegalStateException.class, () -> client.send(id, "{}"));
            assertInstanceOf(InterruptedException.class, error.getCause());
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }
}
