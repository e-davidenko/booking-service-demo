package com.e.davidenko.bookingservice.adapter.repository.employee;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.UUID;

interface EmployeeMongoRepository extends MongoRepository<EmployeeDocument, UUID> {
}
