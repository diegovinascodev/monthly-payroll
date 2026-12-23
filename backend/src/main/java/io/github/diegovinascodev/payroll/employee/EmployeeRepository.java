package io.github.diegovinascodev.payroll.employee;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    List<Employee> findAllByOrderByFullName();

    List<Employee> findByHiredOnLessThanEqualOrderByFullName(LocalDate day);
}
