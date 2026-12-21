package com.e.davidenko.bookingservice.adapter.repository.employee;

import com.e.davidenko.bookingservice.boundary.repository.employee.EmployeeRepository;
import com.e.davidenko.bookingservice.domain.entity.employee.EmployeeId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class EmployeeRepositoryAdapter implements EmployeeRepository {
    private final EmployeeMongoRepository employees;

    @Override
    public boolean exists(EmployeeId id) {
        return employees.existsById(id.getValue());
    }
}
