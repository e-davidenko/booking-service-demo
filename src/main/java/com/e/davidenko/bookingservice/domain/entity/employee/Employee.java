package com.e.davidenko.bookingservice.domain.entity.employee;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Участник коворкинга. При создании брони используется его идентификатор.
 *
 * @author e-davidenko
 * @since 18.12.2026
 */
@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public final class Employee {
    private final EmployeeId employeeId;
    private final EmployeeName name;

    public static Employee createEmployee(EmployeeId employeeId, EmployeeName name) {
        if (employeeId == null) {
            throw EmployeeError.employeeIdRequired();
        }
        if (name == null) {
            throw EmployeeError.employeeNameRequired();
        }
        return new Employee(employeeId, name);
    }
}
