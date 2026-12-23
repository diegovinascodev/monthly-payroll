package io.github.diegovinascodev.payroll.calculation;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Values set by law, in force from a date until the next row replaces them. */
public record LegalValues(
        LocalDate validFrom,
        BigDecimal minimumWage,
        BigDecimal transportAllowance,
        BigDecimal monthlyHours,
        BigDecimal sundaySurcharge) {
}
