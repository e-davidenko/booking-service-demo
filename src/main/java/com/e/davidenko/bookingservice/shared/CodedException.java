package com.e.davidenko.bookingservice.shared;

import lombok.Getter;

/**
 * Ошибка с устойчивым кодом для вызывающего кода. Текст сообщения содержит детали
 * конкретного случая и может меняться. Стек вызовов не сохраняется.
 */
@Getter
public final class CodedException extends RuntimeException {
    private final String code;

    public CodedException(String code, String message) {
        super(message, null, false, false);
        this.code = code;
    }
}
