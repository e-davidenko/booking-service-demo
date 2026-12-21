package com.e.davidenko.bookingservice.adapter.controller;

import com.e.davidenko.bookingservice.shared.CodedException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class CodedExceptionHandler {
    public record ApiError(String code, String message) {}

    @ExceptionHandler(CodedException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
    public ApiError handle(CodedException error) {
        return new ApiError(error.getCode(), error.getMessage());
    }
}
