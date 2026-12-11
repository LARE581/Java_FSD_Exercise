package com.employeemanagement.service;

import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.stereotype.Service;

import com.employeemanagement.dto.EmployeeRequest;
import com.employeemanagement.model.Employee;
import com.employeemanagement.repository.EmployeeRepository;

@Service
public class EmployeeService {
    private final EmployeeRepository repository;

    public EmployeeService(EmployeeRepository repository) {
        this.repository = repository;
    }

    public Employee addEmployee(EmployeeRequest request) {
        if (repository.existsByEmailIgnoreCase(request.getEmail())) {
            throw new IllegalArgumentException("An employee with this email already exists");
        }
        Employee employee = new Employee();
        copyRequestToEmployee(request, employee);
        employee.setActive(true);
        return repository.save(employee);
    }

    public List<Employee> addMultipleEmployees(List<EmployeeRequest> requests) {
        // Validate duplicates within the submitted batch as well as existing records.
        java.util.Set<String> emails = new java.util.HashSet<>();
        for (EmployeeRequest request : requests) {
            String email = request.getEmail().trim().toLowerCase();
            if (!emails.add(email) || repository.existsByEmailIgnoreCase(email)) {
                throw new IllegalArgumentException("Duplicate employee email: " + request.getEmail());
            }
        }
        List<Employee> employees = requests.stream().map(request -> {
            Employee employee = new Employee();
            copyRequestToEmployee(request, employee);
            employee.setActive(true);
            return employee;
        }).toList();
        return repository.saveAll(employees);
    }

    public List<Employee> getAllEmployees() {
        return repository.findAll();
    }

    public Employee getEmployeeById(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Employee not found with ID: " + id));
    }

    public Employee updateEmployee(String id, EmployeeRequest request) {
        Employee employee = getEmployeeById(id);
        if (repository.existsByEmailIgnoreCaseAndIdNot(request.getEmail(), id)) {
            throw new IllegalArgumentException("Another employee already uses this email");
        }
        copyRequestToEmployee(request, employee);
        return repository.save(employee);
    }

    public void deleteEmployee(String id) {
        Employee employee = getEmployeeById(id);
        repository.delete(employee);
    }

    public List<Employee> searchByName(String name) {
        return repository.findByFullNameContainingIgnoreCase(name);
    }

    public List<Employee> searchByDepartment(String department) {
        return repository.findByDepartmentIgnoreCase(department);
    }

    public Employee updateEmployeeStatus(String id, boolean active) {
        Employee employee = getEmployeeById(id);
        employee.setActive(active);
        return repository.save(employee);
    }

    private void copyRequestToEmployee(EmployeeRequest request, Employee employee) {
        employee.setFullName(request.getFullName().trim());
        employee.setEmail(request.getEmail().trim().toLowerCase());
        employee.setPhone(request.getPhone().trim());
        employee.setDepartment(request.getDepartment().trim());
        employee.setDesignation(request.getDesignation().trim());
        employee.setSalary(request.getSalary());
        employee.setJoiningDate(request.getJoiningDate());
        employee.setEmploymentType(request.getEmploymentType());
    }
}
