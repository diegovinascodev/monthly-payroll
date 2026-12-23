package io.github.diegovinascodev.payroll.calculation;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * One line of a payslip, in whole pesos.
 *
 * @param day      the day the hours were worked, or null for lines that cover the month
 * @param quantity days or hours, or null when the line is a percent of the base
 * @param base     what the percent is taken from: the value of a normal hour, or the contribution base
 * @param percent  percent applied, or null when there is none
 */
public record PayslipLine(Concept concept, LocalDate day, BigDecimal quantity, BigDecimal base, BigDecimal percent,
        BigDecimal amount) {
}
