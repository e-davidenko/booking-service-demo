package com.e.davidenko.bookingservice.infra.notification;

import com.e.davidenko.bookingservice.adapter.client.notification.StubNotificationClient;
import com.e.davidenko.bookingservice.adapter.scheduler.OutboxScheduler;
import com.e.davidenko.bookingservice.boundary.client.notification.NotificationClient;
import com.e.davidenko.bookingservice.boundary.repository.outbox.NotificationOutboxRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnProperty(name = "booking.notifications.enabled", havingValue = "true", matchIfMissing = true)
class NotificationConfiguration {
    @Bean
    NotificationClient notificationClient() {
        return new StubNotificationClient();
    }

    @Bean
    OutboxScheduler outboxScheduler(NotificationOutboxRepository outbox, NotificationClient client,
                                    @Value("${booking.notifications.batch-size:20}") int batchSize,
                                    @Value("${booking.notifications.max-attempts:3}") int maxAttempts) {
        if (batchSize < 1) {
            throw new IllegalArgumentException("booking.notifications.batch-size must be positive");
        }
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("booking.notifications.max-attempts must be positive");
        }
        return new OutboxScheduler(outbox, client, batchSize, maxAttempts);
    }
}
