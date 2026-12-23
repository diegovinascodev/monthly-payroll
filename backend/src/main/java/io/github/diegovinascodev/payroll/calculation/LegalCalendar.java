package io.github.diegovinascodev.payroll.calculation;

import java.time.LocalDate;
import java.util.Collection;
import java.util.TreeMap;

/** Answers which values were in force on a given day. */
public final class LegalCalendar {

    private final TreeMap<LocalDate, LegalValues> byDate = new TreeMap<>();

    public LegalCalendar(Collection<LegalValues> values) {
        values.forEach(v -> byDate.put(v.validFrom(), v));
    }

    public LegalValues on(LocalDate day) {
        var entry = byDate.floorEntry(day);
        if (entry == null) {
            throw new NoValuesInForceException(day);
        }
        return entry.getValue();
    }
}
