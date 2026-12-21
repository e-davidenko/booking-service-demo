package com.e.davidenko.bookingservice.domain.entity.room;

/** Версия комнаты, по которой репозиторий проверяет актуальность прочитанного расписания. */
public record ScheduleVersion(long value) {
}
