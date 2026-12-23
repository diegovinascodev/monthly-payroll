package io.github.diegovinascodev.payroll.calculation;

import java.math.BigDecimal;
import java.util.List;

/** The totals are always the sum of the lines, so what is printed adds up. */
public record Payslip(int workedDays, List<PayslipLine> lines) {

    public BigDecimal earnings() {
        return sum(true);
    }

    public BigDecimal deductions() {
        return sum(false);
    }

    public BigDecimal netPay() {
        return earnings().subtract(deductions());
    }

    private BigDecimal sum(boolean earning) {
        return lines.stream()
                .filter(line -> line.concept().isEarning() == earning)
                .map(PayslipLine::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
