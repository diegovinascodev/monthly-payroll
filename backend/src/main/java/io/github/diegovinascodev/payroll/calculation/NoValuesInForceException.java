package io.github.diegovinascodev.payroll.calculation;

import java.time.LocalDate;

public class NoValuesInForceException extends RuntimeException {

    public NoValuesInForceException(LocalDate day) {
        super("There are no legal values for " + day);
    }
}
