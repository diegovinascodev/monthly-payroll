package io.github.diegovinascodev.payroll.employee;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String fullName;
    private String position;
    private BigDecimal monthlySalary;
    private LocalDate hiredOn;

    protected Employee() {
    }

    public Employee(String fullName, String position, BigDecimal monthlySalary, LocalDate hiredOn) {
        update(fullName, position, monthlySalary, hiredOn);
    }

    public final void update(String fullName, String position, BigDecimal monthlySalary, LocalDate hiredOn) {
        this.fullName = fullName.strip();
        this.position = position.strip();
        this.monthlySalary = monthlySalary;
        this.hiredOn = hiredOn;
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPosition() {
        return position;
    }

    public BigDecimal getMonthlySalary() {
        return monthlySalary;
    }

    public LocalDate getHiredOn() {
        return hiredOn;
    }
}
