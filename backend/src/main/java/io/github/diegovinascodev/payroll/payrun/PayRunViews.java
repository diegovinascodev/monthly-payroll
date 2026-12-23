package io.github.diegovinascodev.payroll.payrun;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.function.Function;

import io.github.diegovinascodev.payroll.calculation.EntryType;
import io.github.diegovinascodev.payroll.calculation.Payslip;
import io.github.diegovinascodev.payroll.calculation.PayslipLine;
import io.github.diegovinascodev.payroll.employee.Employee;

/** What the API answers about a month. */
final class PayRunViews {

    private PayRunViews() {
    }

    record Summary(Long id, YearMonth month, PayRun.Status status, LocalDate closedOn) {

        static Summary of(PayRun run) {
            return new Summary(run.getId(), run.getMonth(), run.getStatus(), run.getClosedOn());
        }
    }

    record Detail(Long id, YearMonth month, PayRun.Status status, LocalDate closedOn, BigDecimal earnings,
            BigDecimal deductions, BigDecimal netPay, List<PayslipView> payslips) {

        static Detail of(PayRun run, List<PayslipView> payslips) {
            return new Detail(run.getId(), run.getMonth(), run.getStatus(), run.getClosedOn(),
                    sum(payslips, PayslipView::earnings), sum(payslips, PayslipView::deductions),
                    sum(payslips, PayslipView::netPay), payslips);
        }

        private static BigDecimal sum(List<PayslipView> payslips, Function<PayslipView, BigDecimal> amount) {
            return payslips.stream().map(amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        }
    }

    record PayslipView(Long employeeId, String fullName, String position, BigDecimal monthlySalary, int workedDays,
            List<PayslipLine> lines, BigDecimal earnings, BigDecimal deductions, BigDecimal netPay,
            List<EntryView> entries) {

        static PayslipView live(Employee e, Payslip p, List<EntryView> entries) {
            return new PayslipView(e.getId(), e.getFullName(), e.getPosition(), e.getMonthlySalary(), p.workedDays(),
                    p.lines(), p.earnings(), p.deductions(), p.netPay(), entries);
        }

        static PayslipView closed(ClosedPayslip c, List<EntryView> entries) {
            Payslip p = c.toPayslip();
            return new PayslipView(c.getEmployeeId(), c.getFullName(), c.getPosition(), c.getMonthlySalary(),
                    p.workedDays(), p.lines(), p.earnings(), p.deductions(), p.netPay(), entries);
        }
    }

    record EntryView(Long id, EntryType type, LocalDate day, BigDecimal quantity) {

        static EntryView of(WorkEntryRow row) {
            var entry = row.toEntry();
            return new EntryView(row.getId(), entry.type(), entry.day(), entry.quantity());
        }
    }
}
