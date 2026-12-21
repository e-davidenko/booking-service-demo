package com.e.davidenko.bookingservice.domain;

import com.e.davidenko.bookingservice.domain.entity.employee.Employee;
import com.e.davidenko.bookingservice.domain.entity.employee.EmployeeError;
import com.e.davidenko.bookingservice.domain.entity.employee.EmployeeId;
import com.e.davidenko.bookingservice.domain.entity.employee.EmployeeName;
import com.e.davidenko.bookingservice.shared.CodedException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class EmployeeTest {
    private final EmployeeId id = EmployeeId.of(UUID.randomUUID());
    private final EmployeeName name = EmployeeName.of("Анна Орлова");

    @Test
    void createsEmployeeWithProvidedIdAndName() {
        var employee = Employee.createEmployee(id, name);

        assertEquals(id, employee.getEmployeeId());
        assertEquals("Анна Орлова", employee.getName().getValue());
    }

    @Test
    void requiresIdAndName() {
        assertEquals(EmployeeError.EMPLOYEE_ID_REQUIRED,
                assertThrows(CodedException.class, () -> Employee.createEmployee(null, name)).getCode());
        assertEquals(EmployeeError.EMPLOYEE_NAME_REQUIRED,
                assertThrows(CodedException.class, () -> Employee.createEmployee(id, null)).getCode());
    }

    @Test
    void rejectsMissingOrBlankName() {
        for (String value : new String[]{null, "", "  "}) {
            assertEquals(EmployeeError.EMPLOYEE_NAME_REQUIRED,
                    assertThrows(CodedException.class, () -> EmployeeName.of(value)).getCode());
        }
    }
}
