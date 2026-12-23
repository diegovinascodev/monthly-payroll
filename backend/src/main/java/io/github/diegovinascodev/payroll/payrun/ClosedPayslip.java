package io.github.diegovinascodev.payroll.payrun;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import io.github.diegovinascodev.payroll.calculation.Concept;
import io.github.diegovinascodev.payroll.calculation.Payslip;
import io.github.diegovinascodev.payroll.calculation.PayslipLine;
import io.github.diegovinascodev.payroll.employee.Employee;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;

/**
 * A copy of the payslip as it was when the month was closed, with the name and the salary of that day.
 * A later raise or a new law cannot change it.
 */
@Entity
class ClosedPayslip {

    @Embeddable
    static class Line {

        @Enumerated(EnumType.STRING)
        @JdbcTypeCode(SqlTypes.VARCHAR)
        private Concept concept;
        private LocalDate workDay;
        private BigDecimal quantity;
        @Column(name = "base_amount")
        private BigDecimal base;
        @Column(name = "percent_applied")
        private BigDecimal percent;
        private BigDecimal amount;

        protected Line() {
        }

        private Line(PayslipLine line) {
            this.concept = line.concept();
            this.workDay = line.day();
            this.quantity = line.quantity();
            this.base = line.base();
            this.percent = line.percent();
            this.amount = line.amount();
        }

        private PayslipLine toLine() {
            return new PayslipLine(concept, workDay, quantity, base, percent, amount);
        }
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long payRunId;
    private Long employeeId;
    private String fullName;
    private String position;
    private BigDecimal monthlySalary;
    private int workedDays;
    @ElementCollection
    @CollectionTable(name = "closed_payslip_line", joinColumns = @JoinColumn(name = "payslip_id"))
    @OrderColumn(name = "line_order")
    @BatchSize(size = 100)
    private List<Line> lines = new ArrayList<>();

    protected ClosedPayslip() {
    }

    ClosedPayslip(Long payRunId, Employee employee, Payslip payslip) {
        this.payRunId = payRunId;
        this.employeeId = employee.getId();
        this.fullName = employee.getFullName();
        this.position = employee.getPosition();
        this.monthlySalary = employee.getMonthlySalary();
        this.workedDays = payslip.workedDays();
        payslip.lines().forEach(line -> lines.add(new Line(line)));
    }

    Payslip toPayslip() {
        return new Payslip(workedDays, lines.stream().map(Line::toLine).toList());
    }

    Long getEmployeeId() {
        return employeeId;
    }

    String getFullName() {
        return fullName;
    }

    String getPosition() {
        return position;
    }

    BigDecimal getMonthlySalary() {
        return monthlySalary;
    }
}
