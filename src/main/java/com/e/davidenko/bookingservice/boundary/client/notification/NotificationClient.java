package com.e.davidenko.bookingservice.boundary.client.notification;

import java.util.UUID;

public interface NotificationClient {
    /**
     * Выполняет одну попытку доставки. При повторной отправке того же события
     * идентификатор сохраняется, чтобы получатель мог распознать дубликат.
     *
     * @throws RuntimeException если попытка завершилась неудачно и её нужно повторить
     */
    void send(UUID eventId, String payload);
}
