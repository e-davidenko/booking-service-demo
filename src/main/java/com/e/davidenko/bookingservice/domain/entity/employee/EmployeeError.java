package com.e.davidenko.bookingservice.domain.entity.employee;

import com.e.davidenko.bookingservice.shared.CodedException;

import java.util.UUID;

public final class EmployeeError {
    public static final String EMPLOYEE_ID_REQUIRED = "a11f1154-002";
    public static final String EMPLOYEE_NAME_REQUIRED = "a11f1154-011";
    public static final String EMPLOYEE_NOT_FOUND = "a11f1154-015";

    private EmployeeError() {
    }

    public static CodedException employeeNotFound(UUID id) {
        return new CodedException(EMPLOYEE_NOT_FOUND, "Employee not found (id=%s)".formatted(id));
    }

    public static CodedException employeeIdRequired() {
        return new CodedException(EMPLOYEE_ID_REQUIRED, "Employee ID is required");
    }

    public static CodedException employeeNameRequired() {
        return new CodedException(EMPLOYEE_NAME_REQUIRED, "Employee name is required");
    }
}
