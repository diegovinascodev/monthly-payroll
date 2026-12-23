package io.github.diegovinascodev.payroll.calculation;

/** What a payslip line is about, and whether it adds to the pay or takes from it. */
public enum Concept {
    SALARY(true),
    DAY_OVERTIME(true),
    NIGHT_OVERTIME(true),
    SUNDAY_DAY_OVERTIME(true),
    SUNDAY_NIGHT_OVERTIME(true),
    NIGHT_SURCHARGE(true),
    TRANSPORT_ALLOWANCE(true),
    HEALTH(false),
    PENSION(false),
    SOLIDARITY_FUND(false);

    private final boolean earning;

    Concept(boolean earning) {
        this.earning = earning;
    }

    public boolean isEarning() {
        return earning;
    }
}
