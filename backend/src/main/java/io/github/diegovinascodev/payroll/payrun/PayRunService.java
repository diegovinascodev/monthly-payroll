package io.github.diegovinascodev.payroll.payrun;

import static java.util.stream.Collectors.groupingBy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.diegovinascodev.payroll.calculation.EntryType;
import io.github.diegovinascodev.payroll.calculation.LegalCalendar;
import io.github.diegovinascodev.payroll.calculation.Payslip;
import io.github.diegovinascodev.payroll.calculation.PayslipCalculator;
import io.github.diegovinascodev.payroll.calculation.WorkEntry;
import io.github.diegovinascodev.payroll.employee.Employee;
import io.github.diegovinascodev.payroll.employee.EmployeeRepository;
import io.github.diegovinascodev.payroll.payrun.PayRunViews.Detail;
import io.github.diegovinascodev.payroll.payrun.PayRunViews.EntryView;
import io.github.diegovinascodev.payroll.payrun.PayRunViews.PayslipView;
import io.github.diegovinascodev.payroll.payrun.PayRunViews.Summary;
import io.github.diegovinascodev.payroll.values.LegalValuesRepository;
import io.github.diegovinascodev.payroll.values.LegalValuesRow;
import io.github.diegovinascodev.payroll.web.RuleException;

@Service
class PayRunService {

    private static final BigDecimal HOURS_IN_A_DAY = BigDecimal.valueOf(24);

    private final PayRunRepository payRuns;
    private final WorkEntryRepository entries;
    private final ClosedPayslipRepository closedPayslips;
    private final EmployeeRepository employees;
    private final LegalValuesRepository legalValues;
    private final Clock clock;

    PayRunService(PayRunRepository payRuns, WorkEntryRepository entries, ClosedPayslipRepository closedPayslips,
            EmployeeRepository employees, LegalValuesRepository legalValues, Clock clock) {
        this.payRuns = payRuns;
        this.entries = entries;
        this.closedPayslips = closedPayslips;
        this.employees = employees;
        this.legalValues = legalValues;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    List<Summary> list() {
        return payRuns.findAllByOrderByFirstDayDesc().stream().map(Summary::of).toList();
    }

    @Transactional
    Summary open(YearMonth month) {
        calendar().on(month.atDay(1)); // refuses a month the law table does not cover
        if (payRuns.existsByFirstDay(month.atDay(1))) {
            throw RuleException.conflict("MONTH_ALREADY_EXISTS");
        }
        return Summary.of(payRuns.save(new PayRun(month)));
    }

    @Transactional(readOnly = true)
    Detail detail(Long id) {
        PayRun run = payRuns.findById(id).orElseThrow(PayRunService::notFound);
        Map<Long, List<WorkEntryRow>> byEmployee = entriesByEmployee(id);
        PayslipCalculator calculator = new PayslipCalculator(calendar());
        List<PayslipView> payslips = run.isClosed()
                ? closedPayslips.findByPayRunIdOrderByFullName(id).stream()
                        .map(c -> PayslipView.closed(c, views(byEmployee, c.getEmployeeId()))).toList()
                : employeesOf(run).stream()
                        .map(e -> PayslipView.live(e, calculate(calculator, run, e, byEmployee), views(byEmployee, e.getId()))).toList();
        return Detail.of(run, payslips);
    }

    @Transactional
    void addEntry(Long id, Long employeeId, WorkEntry entry) {
        PayRun run = openRunForChange(id);
        Employee employee = employees.findById(employeeId)
                .orElseThrow(() -> RuleException.notFound("EMPLOYEE_NOT_FOUND"));
        check(entry, run, employee);
        entries.save(new WorkEntryRow(id, employeeId, entry));
    }

    @Transactional
    void removeEntry(Long id, Long entryId) {
        openRunForChange(id);
        WorkEntryRow row = entries.findById(entryId).filter(e -> e.getPayRunId().equals(id))
                .orElseThrow(() -> RuleException.notFound("ENTRY_NOT_FOUND"));
        entries.delete(row);
    }

    /** Keeps a copy of every payslip. From here on the month is read from those copies and never worked out again. */
    @Transactional
    void close(Long id) {
        PayRun run = openRunForChange(id);
        List<Employee> paid = employeesOf(run);
        if (paid.isEmpty()) {
            throw RuleException.invalid("NOBODY_TO_PAY");
        }
        Map<Long, List<WorkEntryRow>> byEmployee = entriesByEmployee(id);
        PayslipCalculator calculator = new PayslipCalculator(calendar());
        closedPayslips.saveAll(paid.stream()
                .map(e -> new ClosedPayslip(id, e, calculate(calculator, run, e, byEmployee))).toList());
        run.close(LocalDate.now(clock));
    }

    private void check(WorkEntry entry, PayRun run, Employee employee) {
        if (!YearMonth.from(entry.day()).equals(run.getMonth())) {
            throw RuleException.invalid("DAY_OUTSIDE_MONTH");
        }
        if (entry.day().isBefore(employee.getHiredOn())) {
            throw RuleException.invalid("DAY_BEFORE_HIRING");
        }
        if (entry.type().isWeekdayOvertime() && entry.day().getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw RuleException.invalid("SUNDAY_NEEDS_SUNDAY_TYPE");
        }
        if (entry.type().isPaidByTheHour() && entry.quantity().compareTo(HOURS_IN_A_DAY) > 0) {
            throw RuleException.invalid("TOO_MANY_HOURS");
        }
        if (entry.type() == EntryType.UNPAID_LEAVE
                && (entry.quantity().stripTrailingZeros().scale() > 0 || entry.quantity().intValue() > 30)) {
            throw RuleException.invalid("LEAVE_IS_WHOLE_DAYS");
        }
    }

    private PayRun openRunForChange(Long id) {
        PayRun run = payRuns.findForChange(id).orElseThrow(PayRunService::notFound);
        if (run.isClosed()) {
            throw RuleException.conflict("MONTH_IS_CLOSED");
        }
        return run;
    }

    private static Payslip calculate(PayslipCalculator calculator, PayRun run, Employee employee,
            Map<Long, List<WorkEntryRow>> byEmployee) {
        List<WorkEntry> own = byEmployee.getOrDefault(employee.getId(), List.of()).stream()
                .map(WorkEntryRow::toEntry).toList();
        return calculator.calculate(run.getMonth(), employee.getMonthlySalary(), employee.getHiredOn(), own);
    }

    private LegalCalendar calendar() {
        return new LegalCalendar(legalValues.findAllByOrderByValidFrom().stream().map(LegalValuesRow::toValues).toList());
    }

    private List<Employee> employeesOf(PayRun run) {
        return employees.findByHiredOnLessThanEqualOrderByFullName(run.getMonth().atEndOfMonth());
    }

    private Map<Long, List<WorkEntryRow>> entriesByEmployee(Long id) {
        return entries.findByPayRunIdOrderByWorkDayAscIdAsc(id).stream().collect(groupingBy(WorkEntryRow::getEmployeeId));
    }

    private static List<EntryView> views(Map<Long, List<WorkEntryRow>> byEmployee, Long employeeId) {
        return byEmployee.getOrDefault(employeeId, List.of()).stream().map(EntryView::of).toList();
    }

    private static RuleException notFound() {
        return RuleException.notFound("MONTH_NOT_FOUND");
    }
}
