package io.github.diegovinascodev.payroll.employee;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.github.diegovinascodev.payroll.web.RuleException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/employees")
class EmployeeController {

    record EmployeeRequest(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Size(max = 80) String position,
            @NotNull @Positive @Digits(integer = 10, fraction = 0) BigDecimal monthlySalary,
            @NotNull LocalDate hiredOn) {
    }

    record EmployeeResponse(Long id, String fullName, String position, BigDecimal monthlySalary, LocalDate hiredOn) {

        static EmployeeResponse of(Employee e) {
            return new EmployeeResponse(e.getId(), e.getFullName(), e.getPosition(), e.getMonthlySalary(), e.getHiredOn());
        }
    }

    private final EmployeeRepository employees;

    EmployeeController(EmployeeRepository employees) {
        this.employees = employees;
    }

    @GetMapping
    List<EmployeeResponse> list() {
        return employees.findAllByOrderByFullName().stream().map(EmployeeResponse::of).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    EmployeeResponse create(@Valid @RequestBody EmployeeRequest r) {
        return EmployeeResponse.of(employees.save(
                new Employee(r.fullName(), r.position(), r.monthlySalary(), r.hiredOn())));
    }

    @PutMapping("/{id}")
    @Transactional
    EmployeeResponse update(@PathVariable Long id, @Valid @RequestBody EmployeeRequest r) {
        Employee employee = employees.findById(id).orElseThrow(() -> RuleException.notFound("EMPLOYEE_NOT_FOUND"));
        employee.update(r.fullName(), r.position(), r.monthlySalary(), r.hiredOn());
        return EmployeeResponse.of(employee);
    }
}
