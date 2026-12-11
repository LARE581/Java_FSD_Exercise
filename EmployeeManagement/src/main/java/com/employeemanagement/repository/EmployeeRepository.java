package com.employeemanagement.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;
import com.employeemanagement.model.Employee;

public interface EmployeeRepository extends MongoRepository<Employee, String> {
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, String id);
    Optional<Employee> findByEmailIgnoreCase(String email);
    List<Employee> findByFullNameContainingIgnoreCase(String fullName);
    List<Employee> findByDepartmentIgnoreCase(String department);
}
