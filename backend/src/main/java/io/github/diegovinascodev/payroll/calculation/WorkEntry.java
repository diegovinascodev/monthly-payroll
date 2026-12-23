package io.github.diegovinascodev.payroll.calculation;

import java.math.BigDecimal;
import java.time.LocalDate;

public record WorkEntry(EntryType type, LocalDate day, BigDecimal quantity) {
}
