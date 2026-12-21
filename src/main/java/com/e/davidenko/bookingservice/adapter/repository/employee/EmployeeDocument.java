package com.e.davidenko.bookingservice.adapter.repository.employee;

import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.annotation.Id;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Document("employees")
@Getter
@Setter
public class EmployeeDocument {
    @Id
    private UUID id;
    private String name;
}
