package com.employeemanagement.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.employeemanagement.dto.EmployeeRequest;
import com.employeemanagement.model.Employee;
import com.employeemanagement.service.EmployeeService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {
    private final EmployeeService service;

    public EmployeeController(EmployeeService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Employee addEmployee(@Valid @RequestBody EmployeeRequest request) {
        return service.addEmployee(request);
    }

    @PostMapping("/bulk")
    @ResponseStatus(HttpStatus.CREATED)
    public List<Employee> addMultipleEmployees(
            @Valid @RequestBody List<@Valid EmployeeRequest> requests) {
        return service.addMultipleEmployees(requests);
    }

    @GetMapping
    public List<Employee> getAllEmployees() {
        return service.getAllEmployees();
    }

    @GetMapping("/{id}")
    public Employee getEmployeeById(@PathVariable String id) {
        return service.getEmployeeById(id);
    }

    @PutMapping("/{id}")
    public Employee updateEmployee(@PathVariable String id,
                                   @Valid @RequestBody EmployeeRequest request) {
        return service.updateEmployee(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEmployee(@PathVariable String id) {
        service.deleteEmployee(id);
    }

    @GetMapping("/search/name")
    public List<Employee> searchByName(@RequestParam String name) {
        return service.searchByName(name);
    }

    @GetMapping("/search/department")
    public List<Employee> searchByDepartment(@RequestParam String department) {
        return service.searchByDepartment(department);
    }

    @PatchMapping("/{id}/status")
    public Employee updateEmployeeStatus(@PathVariable String id,
                                         @RequestParam boolean active) {
        return service.updateEmployeeStatus(id, active);
    }
}
