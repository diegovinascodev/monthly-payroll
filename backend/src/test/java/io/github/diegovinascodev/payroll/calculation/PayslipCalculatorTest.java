package io.github.diegovinascodev.payroll.calculation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PayslipCalculatorTest {

    private static final YearMonth JULY = YearMonth.of(2026, 7);
    private static final LocalDate LONG_AGO = LocalDate.of(2024, 2, 1);

    private final PayslipCalculator calculator = new PayslipCalculator(new LegalCalendar(List.of(
            values("2026-01-01", 220, 80), values("2026-07-01", 220, 90), values("2026-07-15", 210, 90))));

    @Test
    void aPlainMonthPaysTheSalaryMinusHealthAndPension() {
        Payslip payslip = calculate("4200000");

        assertThat(amount(payslip, Concept.HEALTH)).isEqualByComparingTo("168000");
        assertThat(amount(payslip, Concept.PENSION)).isEqualByComparingTo("168000");
        assertThat(payslip.netPay()).isEqualByComparingTo("3864000");
    }

    @Test
    void theSameHourIsWorthMoreOnceTheMonthHasFewerHours() {
        Payslip payslip = calculate("2310000", hours(EntryType.DAY_OVERTIME, "2026-07-14", "1"),
                hours(EntryType.DAY_OVERTIME, "2026-07-15", "1"));

        // 2,310,000 / 220 = 10,500 and 2,310,000 / 210 = 11,000, both paid at 125%
        assertThat(payslip.lines()).filteredOn(line -> line.concept() == Concept.DAY_OVERTIME)
                .extracting(PayslipLine::amount)
                .containsExactly(new BigDecimal("13125"), new BigDecimal("13750"));
        assertThat(payslip.lines()).filteredOn(line -> line.concept() == Concept.DAY_OVERTIME)
                .extracting(PayslipLine::base)
                .containsExactly(new BigDecimal("10500.00"), new BigDecimal("11000.00"));
    }

    @ParameterizedTest(name = "{0} on {1} pays {2}% of the hour")
    @CsvSource({
            "DAY_OVERTIME,          2026-07-20, 125",
            "NIGHT_OVERTIME,        2026-07-20, 175",
            "NIGHT_SURCHARGE,       2026-07-20, 35",
            "SUNDAY_DAY_OVERTIME,   2026-06-28, 205",
            "SUNDAY_DAY_OVERTIME,   2026-07-05, 215",
            "SUNDAY_NIGHT_OVERTIME, 2026-07-05, 265"})
    void eachKindOfHourHasItsPercent(EntryType type, LocalDate day, BigDecimal percent) {
        Payslip payslip = calculator.calculate(YearMonth.from(day), new BigDecimal("2100000"), LONG_AGO,
                List.of(new WorkEntry(type, day, BigDecimal.ONE)));

        assertThat(payslip.lines()).filteredOn(line -> line.concept() == type.concept()).singleElement()
                .satisfies(line -> assertThat(line.percent()).isEqualByComparingTo(percent));
    }

    @ParameterizedTest(name = "salary {0} gets {1} of transport allowance")
    @CsvSource({"1750905, 249095", "3501810, 249095", "3501811, 0"})
    void transportAllowanceStopsAboveTwoMinimumWages(String salary, BigDecimal expected) {
        assertThat(amount(calculate(salary), Concept.TRANSPORT_ALLOWANCE)).isEqualByComparingTo(expected);
    }

    @Test
    void overtimeCountsTowardsTheTransportLimit() {
        Payslip payslip = calculate("3501810", hours(EntryType.DAY_OVERTIME, "2026-07-20", "1"));

        assertThat(amount(payslip, Concept.TRANSPORT_ALLOWANCE)).isZero();
    }

    @ParameterizedTest(name = "{0} minimum wages pay {1}%")
    @CsvSource({"3.99, 0", "4, 1.0", "15.99, 1.0", "16, 1.2", "17, 1.4", "18, 1.6", "19, 1.8", "20, 2", "24, 2"})
    void solidarityFundGrowsWithTheSalary(BigDecimal wages, BigDecimal percent) {
        BigDecimal salary = wages.multiply(new BigDecimal("1750905"));
        BigDecimal expected = salary.multiply(percent).movePointLeft(2).setScale(0, java.math.RoundingMode.HALF_UP);

        assertThat(amount(calculate(salary.toPlainString()), Concept.SOLIDARITY_FUND)).isEqualByComparingTo(expected);
    }

    @Test
    void contributionsStopGrowingAtTwentyFiveMinimumWages() {
        assertThat(amount(calculate("60000000"), Concept.HEALTH)).isEqualByComparingTo("1750905");
    }

    @Test
    void unpaidLeaveTakesDaysFromTheSalaryAndTheAllowance() {
        Payslip payslip = calculate("2100000", hours(EntryType.UNPAID_LEAVE, "2026-07-06", "3"));

        assertThat(payslip.workedDays()).isEqualTo(27);
        assertThat(amount(payslip, Concept.SALARY)).isEqualByComparingTo("1890000");
        assertThat(amount(payslip, Concept.TRANSPORT_ALLOWANCE)).isEqualByComparingTo("224186");
    }

    @ParameterizedTest(name = "hired on day {0} works {1} days")
    @CsvSource({"1, 30", "16, 15", "30, 1", "31, 1"})
    void someoneHiredDuringTheMonthIsPaidFromThatDay(int day, int expected) {
        Payslip payslip = calculator.calculate(JULY, new BigDecimal("3000000"), JULY.atDay(day), List.of());

        assertThat(payslip.workedDays()).isEqualTo(expected);
    }

    @Test
    void theTotalsAreTheSumOfTheLines() {
        Payslip payslip = calculate("1987654", hours(EntryType.NIGHT_OVERTIME, "2026-07-07", "1.5"),
                hours(EntryType.SUNDAY_DAY_OVERTIME, "2026-07-19", "2"), hours(EntryType.NIGHT_SURCHARGE, "2026-07-21", "3"));

        BigDecimal net = payslip.lines().stream()
                .map(line -> line.concept().isEarning() ? line.amount() : line.amount().negate())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(payslip.netPay()).isEqualByComparingTo(net);
        assertThat(payslip.lines()).allSatisfy(line -> assertThat(line.amount().stripTrailingZeros().scale()).isNotPositive());
    }

    @Test
    void aMonthWithoutLegalValuesIsRefused() {
        assertThatThrownBy(() -> calculator.calculate(YearMonth.of(2025, 12), BigDecimal.TEN, LONG_AGO, List.of()))
                .isInstanceOf(NoValuesInForceException.class);
    }

    private Payslip calculate(String salary, WorkEntry... entries) {
        return calculator.calculate(JULY, new BigDecimal(salary), LONG_AGO, List.of(entries));
    }

    private static BigDecimal amount(Payslip payslip, Concept concept) {
        return payslip.lines().stream().filter(line -> line.concept() == concept)
                .map(PayslipLine::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static WorkEntry hours(EntryType type, String day, String quantity) {
        return new WorkEntry(type, LocalDate.parse(day), new BigDecimal(quantity));
    }

    private static LegalValues values(String from, int monthlyHours, int sunday) {
        return new LegalValues(LocalDate.parse(from), new BigDecimal("1750905"), new BigDecimal("249095"),
                BigDecimal.valueOf(monthlyHours), BigDecimal.valueOf(sunday));
    }
}
