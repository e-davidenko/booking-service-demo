package com.e.davidenko.bookingservice.domain.entity.employee;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Value;

import java.util.UUID;

@Value
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class EmployeeId {
    UUID value;

    public static EmployeeId of(UUID value) {
        if (value == null) {
            throw EmployeeError.employeeIdRequired();
        }
        return new EmployeeId(value);
    }
}
