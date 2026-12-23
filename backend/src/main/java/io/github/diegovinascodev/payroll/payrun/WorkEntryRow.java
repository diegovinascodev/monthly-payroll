package io.github.diegovinascodev.payroll.payrun;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import io.github.diegovinascodev.payroll.calculation.EntryType;
import io.github.diegovinascodev.payroll.calculation.WorkEntry;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "work_entry")
class WorkEntryRow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long payRunId;
    private Long employeeId;
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private EntryType entryType;
    private LocalDate workDay;
    private BigDecimal quantity;

    protected WorkEntryRow() {
    }

    WorkEntryRow(Long payRunId, Long employeeId, WorkEntry entry) {
        this.payRunId = payRunId;
        this.employeeId = employeeId;
        this.entryType = entry.type();
        this.workDay = entry.day();
        this.quantity = entry.quantity();
    }

    WorkEntry toEntry() {
        return new WorkEntry(entryType, workDay, quantity);
    }

    Long getId() {
        return id;
    }

    Long getPayRunId() {
        return payRunId;
    }

    Long getEmployeeId() {
        return employeeId;
    }
}
