package io.github.diegovinascodev.payroll.payrun;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

import com.jayway.jsonpath.JsonPath;

/** Goes through the API and the real database, with tables created by Liquibase. */
@SpringBootTest
@AutoConfigureMockMvc
class PayRunApiTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private PayRunRepository payRuns;
    @Autowired
    private TransactionTemplate transaction;

    private int employee;
    private int run;

    @BeforeEach
    void startWithOneEmployeeAndAnOpenMonth() throws Exception {
        for (String table : new String[] {"closed_payslip_line", "closed_payslip", "work_entry", "pay_run", "employee"}) {
            jdbc.update("DELETE FROM " + table);
        }
        employee = id(send(post("/api/employees"), employeeJson("2310000")).andExpect(status().isCreated()));
        run = id(send(post("/api/pay-runs"), "{\"month\":\"2026-07\"}").andExpect(status().isCreated()));
    }

    @Test
    void hoursBeforeAndAfterTheChangeOfLawArePaidDifferently() throws Exception {
        addEntry("DAY_OVERTIME", "2026-07-14", "2").andExpect(status().isCreated());
        addEntry("DAY_OVERTIME", "2026-07-15", "2").andExpect(status().isCreated())
                .andExpect(jsonPath("$.payslips[0].lines[1].amount").value(26250))
                .andExpect(jsonPath("$.payslips[0].lines[2].amount").value(27500));
    }

    @Test
    void aClosedMonthDoesNotChangeWhenTheSalaryDoes() throws Exception {
        double before = netPay(mvc.perform(post("/api/pay-runs/" + run + "/close")).andExpect(status().isOk()));

        send(put("/api/employees/" + employee), employeeJson("9000000")).andExpect(status().isOk());

        assertThat(netPay(mvc.perform(get("/api/pay-runs/" + run)))).isEqualTo(before);
    }

    @Test
    void anOpenMonthFollowsTheSalary() throws Exception {
        double before = netPay(mvc.perform(get("/api/pay-runs/" + run)));

        send(put("/api/employees/" + employee), employeeJson("9000000")).andExpect(status().isOk());

        assertThat(netPay(mvc.perform(get("/api/pay-runs/" + run)))).isGreaterThan(before);
    }

    @Test
    void nothingCanBeAddedOrRemovedOnceTheMonthIsClosed() throws Exception {
        String body = addEntry("NIGHT_OVERTIME", "2026-07-16", "1").andReturn().getResponse().getContentAsString();
        int entry = JsonPath.read(body, "$.payslips[0].entries[0].id");
        mvc.perform(post("/api/pay-runs/" + run + "/close")).andExpect(status().isOk());

        addEntry("DAY_OVERTIME", "2026-07-16", "1").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MONTH_IS_CLOSED"));
        mvc.perform(delete("/api/pay-runs/" + run + "/entries/" + entry)).andExpect(status().isConflict());
        mvc.perform(post("/api/pay-runs/" + run + "/close")).andExpect(status().isConflict());
    }

    @Test
    void twoPeopleClosingAtOnceLeaveOnePayslipEach() throws Exception {
        try (var pool = Executors.newFixedThreadPool(6)) {
            Callable<Integer> close = () -> mvc.perform(post("/api/pay-runs/" + run + "/close"))
                    .andReturn().getResponse().getStatus();
            var answers = pool.invokeAll(IntStream.range(0, 6).mapToObj(i -> close).toList());

            assertThat(answers).extracting(f -> f.get()).containsOnlyOnce(200).contains(409);
        }
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM closed_payslip", Integer.class)).isEqualTo(1);
    }

    @Test
    void hoursSentWhileSomebodyClosesTheMonthWaitAndAreRefused() throws Exception {
        try (var pool = Executors.newSingleThreadExecutor()) {
            Future<Integer> late = transaction.execute(tx -> {
                PayRun closing = payRuns.findForChange((long) run).orElseThrow();
                Future<Integer> request = pool.submit(
                        () -> addEntry("DAY_OVERTIME", "2026-07-16", "1").andReturn().getResponse().getStatus());
                assertThatThrownBy(() -> request.get(500, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
                closing.close(LocalDate.of(2026, 7, 31));
                return request;
            });

            assertThat(late.get(5, TimeUnit.SECONDS)).isEqualTo(409);
        }
    }

    @ParameterizedTest(name = "{0} on {1} for {2} is refused with {3}")
    @CsvSource({
            "DAY_OVERTIME, 2026-08-01, 1, DAY_OUTSIDE_MONTH",
            "DAY_OVERTIME, 2026-07-05, 1, SUNDAY_NEEDS_SUNDAY_TYPE",
            "NIGHT_SURCHARGE, 2026-07-06, 25, TOO_MANY_HOURS",
            "UNPAID_LEAVE, 2026-07-06, 1.5, LEAVE_IS_WHOLE_DAYS"})
    void entriesThatMakeNoSenseAreRefused(String type, String day, String quantity, String code) throws Exception {
        addEntry(type, day, quantity).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value(code));
    }

    @Test
    void aMonthIsOpenedOnceAndOnlyIfTheLawTableCoversIt() throws Exception {
        send(post("/api/pay-runs"), "{\"month\":\"2026-07\"}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MONTH_ALREADY_EXISTS"));
        send(post("/api/pay-runs"), "{\"month\":\"2025-12\"}").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("NO_LEGAL_VALUES"));
    }

    @Test
    void badDataIsRefusedBeforeItReachesTheDatabase() throws Exception {
        send(post("/api/employees"), employeeJson("-1")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/employees")).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void theLegalValuesCanBeRead() throws Exception {
        mvc.perform(get("/api/legal-values")).andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[2].validFrom").value("2026-07-15"))
                .andExpect(jsonPath("$[2].monthlyHours").value(210));
    }

    private ResultActions addEntry(String type, String day, String quantity) throws Exception {
        return send(post("/api/pay-runs/" + run + "/entries"),
                """
                {"employeeId":%d,"type":"%s","day":"%s","quantity":%s}""".formatted(employee, type, day, quantity));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static String employeeJson(String salary) {
        return """
                {"fullName":"Test Person","position":"Analyst","monthlySalary":%s,"hiredOn":"2025-01-15"}""".formatted(salary);
    }

    private static int id(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private static double netPay(ResultActions result) throws Exception {
        Number net = JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.netPay");
        return net.doubleValue();
    }
}
