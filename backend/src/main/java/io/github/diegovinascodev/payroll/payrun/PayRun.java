package io.github.diegovinascodev.payroll.payrun;

import java.time.LocalDate;
import java.time.YearMonth;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** The payroll of one month. While it is open it can change; once closed it is history. */
@Entity
public class PayRun {

    public enum Status { OPEN, CLOSED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private LocalDate firstDay;
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private Status status = Status.OPEN;
    private LocalDate closedOn;

    protected PayRun() {
    }

    PayRun(YearMonth month) {
        this.firstDay = month.atDay(1);
    }

    void close(LocalDate today) {
        this.status = Status.CLOSED;
        this.closedOn = today;
    }

    Long getId() {
        return id;
    }

    YearMonth getMonth() {
        return YearMonth.from(firstDay);
    }

    boolean isClosed() {
        return status == Status.CLOSED;
    }

    Status getStatus() {
        return status;
    }

    LocalDate getClosedOn() {
        return closedOn;
    }
}
