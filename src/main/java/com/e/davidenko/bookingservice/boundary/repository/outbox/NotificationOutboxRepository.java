package com.e.davidenko.bookingservice.boundary.repository.outbox;

import com.e.davidenko.bookingservice.shared.DomainEvent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Хранит события бронирования и координирует обработчики уведомлений.
 * Между получением задания и фиксацией результата обработчик может вызвать внешний сервис.
 */
public interface NotificationOutboxRepository {
    /** Записывает события в уже открытую транзакцию сохранения или отмены брони. */
    void append(UUID bookingId, List<DomainEvent> events);

    /**
     * Одна попытка отправки события.
     *
     * @param id постоянный идентификатор события для устранения дублей
     * @param token уникальный ключ текущей попытки, меняется при повторном захвате
     * @param payload сериализованное событие создания брони
     * @param attempt номер попытки, начиная с единицы
     */
    record Delivery(UUID id, UUID token, String payload, int attempt) {}

    /**
     * Резервирует одно готовое к отправке событие на ограниченное время.
     * После истечения срока другой обработчик может получить его повторно.
     */
    Optional<Delivery> claim();

    /**
     * Отмечает событие доставленным.
     * @return {@code false}, если срок резервирования истёк или событие уже передано другому обработчику
     */
    boolean complete(Delivery delivery);

    /**
     * Планирует повторную отправку с задержкой и сохраняет причину ошибки.
     * @return {@code false}, если текущая попытка уже потеряла право обновлять событие
     */
    boolean retry(Delivery delivery, String error);

    /**
     * Сохраняет причину недоставки и исключает событие из автоматической обработки.
     * @return {@code false}, если попытка уже потеряла право обновлять событие
     */
    boolean recordIncident(Delivery delivery, String error);
}
