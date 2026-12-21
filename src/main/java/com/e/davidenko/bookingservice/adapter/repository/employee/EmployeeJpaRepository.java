package com.e.davidenko.bookingservice.adapter.repository.employee;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface EmployeeJpaRepository extends JpaRepository<EmployeeEntity, UUID> {
}
