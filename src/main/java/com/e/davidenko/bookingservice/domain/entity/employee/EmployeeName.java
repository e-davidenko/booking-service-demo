package com.e.davidenko.bookingservice.domain.entity.employee;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Value;

@Value
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class EmployeeName {
    String value;

    public static EmployeeName of(String value) {
        if (value == null || value.isBlank()) {
            throw EmployeeError.employeeNameRequired();
        }
        return new EmployeeName(value);
    }
}
