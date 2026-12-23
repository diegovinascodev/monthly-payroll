package io.github.diegovinascodev.payroll.calculation;

import java.math.BigDecimal;

/** Something that happened in the month and changes the pay. Quantities are hours, except for leave, which is days. */
public enum EntryType {
    DAY_OVERTIME(Concept.DAY_OVERTIME, 125, false),
    NIGHT_OVERTIME(Concept.NIGHT_OVERTIME, 175, false),
    SUNDAY_DAY_OVERTIME(Concept.SUNDAY_DAY_OVERTIME, 125, true),
    SUNDAY_NIGHT_OVERTIME(Concept.SUNDAY_NIGHT_OVERTIME, 175, true),
    /** A normal hour worked at night. The salary already pays the hour, so only the surcharge is added. */
    NIGHT_SURCHARGE(Concept.NIGHT_SURCHARGE, 35, false),
    UNPAID_LEAVE(null, 0, false);

    private final Concept concept;
    private final int basePercent;
    private final boolean sundayOrHoliday;

    EntryType(Concept concept, int basePercent, boolean sundayOrHoliday) {
        this.concept = concept;
        this.basePercent = basePercent;
        this.sundayOrHoliday = sundayOrHoliday;
    }

    public Concept concept() {
        return concept;
    }

    public boolean isPaidByTheHour() {
        return concept != null;
    }

    public boolean isWeekdayOvertime() {
        return this == DAY_OVERTIME || this == NIGHT_OVERTIME;
    }

    /** Percent of a normal hour that is paid. The Sunday part comes from the values in force that day. */
    BigDecimal percentOfHour(LegalValues values) {
        BigDecimal percent = BigDecimal.valueOf(basePercent);
        return sundayOrHoliday ? percent.add(values.sundaySurcharge()) : percent;
    }
}
