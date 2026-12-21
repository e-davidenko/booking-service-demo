package com.e.davidenko.bookingservice.boundary.repository.employee;

import com.e.davidenko.bookingservice.domain.entity.employee.EmployeeId;

public interface EmployeeRepository {
    boolean exists(EmployeeId id);
}
