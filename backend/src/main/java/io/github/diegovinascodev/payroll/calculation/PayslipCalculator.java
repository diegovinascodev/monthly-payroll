package io.github.diegovinascodev.payroll.calculation;

import static java.math.BigDecimal.ZERO;
import static java.math.RoundingMode.HALF_UP;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * Works out one payslip. It knows nothing about the database or the web, so every rule can be tested on its own.
 * Amounts stay exact until the line is written, and each line is rounded once, to the peso.
 */
public final class PayslipCalculator {

    private static final int DAYS_IN_PAYROLL_MONTH = 30;
    private static final BigDecimal MONTH = BigDecimal.valueOf(DAYS_IN_PAYROLL_MONTH);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal EMPLOYEE_SHARE = BigDecimal.valueOf(4);
    private static final BigDecimal TRANSPORT_LIMIT = BigDecimal.valueOf(2);
    private static final BigDecimal CONTRIBUTION_LIMIT = BigDecimal.valueOf(25);

    private final LegalCalendar calendar;

    public PayslipCalculator(LegalCalendar calendar) {
        this.calendar = calendar;
    }

    public Payslip calculate(YearMonth month, BigDecimal monthlySalary, LocalDate hiredOn, List<WorkEntry> entries) {
        LegalValues values = calendar.on(month.atDay(1));
        int workedDays = workedDays(month, hiredOn, entries);
        BigDecimal days = BigDecimal.valueOf(workedDays);
        List<PayslipLine> lines = new ArrayList<>();

        lines.add(new PayslipLine(Concept.SALARY, null, days, null, null, forDays(monthlySalary, days)));
        entries.stream()
                .filter(entry -> entry.type().isPaidByTheHour())
                .forEach(entry -> lines.add(hours(monthlySalary, entry)));

        BigDecimal contributionBase = lines.stream().map(PayslipLine::amount).reduce(ZERO, BigDecimal::add);
        BigDecimal extraPay = contributionBase.subtract(lines.getFirst().amount());

        if (monthlySalary.add(extraPay).compareTo(values.minimumWage().multiply(TRANSPORT_LIMIT)) <= 0) {
            addIfPaid(lines, new PayslipLine(Concept.TRANSPORT_ALLOWANCE, null, days, null, null,
                    forDays(values.transportAllowance(), days)));
        }

        contributionBase = contributionBase.min(values.minimumWage().multiply(CONTRIBUTION_LIMIT));
        addIfPaid(lines, percent(Concept.HEALTH, contributionBase, EMPLOYEE_SHARE));
        addIfPaid(lines, percent(Concept.PENSION, contributionBase, EMPLOYEE_SHARE));
        addIfPaid(lines, percent(Concept.SOLIDARITY_FUND, contributionBase,
                solidarityPercent(contributionBase, values.minimumWage())));
        return new Payslip(workedDays, List.copyOf(lines));
    }

    /** Payroll months have 30 days, whatever the calendar says. */
    private static int workedDays(YearMonth month, LocalDate hiredOn, List<WorkEntry> entries) {
        int days = DAYS_IN_PAYROLL_MONTH;
        if (YearMonth.from(hiredOn).equals(month)) {
            days = DAYS_IN_PAYROLL_MONTH - Math.min(hiredOn.getDayOfMonth(), DAYS_IN_PAYROLL_MONTH) + 1;
        }
        int leave = entries.stream()
                .filter(entry -> entry.type() == EntryType.UNPAID_LEAVE)
                .mapToInt(entry -> entry.quantity().intValueExact())
                .sum();
        return Math.max(0, days - leave);
    }

    /** The hour is worth what the law said on the day it was worked, not on the day it is paid. */
    private PayslipLine hours(BigDecimal monthlySalary, WorkEntry entry) {
        LegalValues values = calendar.on(entry.day());
        BigDecimal percent = entry.type().percentOfHour(values);
        BigDecimal hour = monthlySalary.divide(values.monthlyHours(), 2, HALF_UP); // only to show it
        BigDecimal amount = monthlySalary.multiply(entry.quantity()).multiply(percent)
                .divide(values.monthlyHours().multiply(HUNDRED), 0, HALF_UP);
        return new PayslipLine(entry.type().concept(), entry.day(), entry.quantity(), hour, percent, amount);
    }

    private static BigDecimal forDays(BigDecimal monthlyAmount, BigDecimal days) {
        return monthlyAmount.multiply(days).divide(MONTH, 0, HALF_UP);
    }

    private static PayslipLine percent(Concept concept, BigDecimal base, BigDecimal percent) {
        return new PayslipLine(concept, null, null, base, percent,
                base.multiply(percent).divide(HUNDRED, 0, HALF_UP));
    }

    /** Law 797 of 2003: nothing below 4 minimum wages, 1% up to 16, then 0.2 more per wage until 2%. */
    private static BigDecimal solidarityPercent(BigDecimal base, BigDecimal minimumWage) {
        if (base.compareTo(minimumWage.multiply(BigDecimal.valueOf(4))) < 0) {
            return ZERO;
        }
        for (int wages = 16, tenths = 10; wages <= 20; wages++, tenths += 2) {
            if (base.compareTo(minimumWage.multiply(BigDecimal.valueOf(wages))) < 0) {
                return BigDecimal.valueOf(tenths, 1);
            }
        }
        return BigDecimal.valueOf(2);
    }

    private static void addIfPaid(List<PayslipLine> lines, PayslipLine line) {
        if (line.amount().signum() > 0) {
            lines.add(line);
        }
    }
}
