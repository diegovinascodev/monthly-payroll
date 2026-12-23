package io.github.diegovinascodev.payroll.payrun;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.github.diegovinascodev.payroll.calculation.EntryType;
import io.github.diegovinascodev.payroll.calculation.WorkEntry;
import io.github.diegovinascodev.payroll.payrun.PayRunViews.Detail;
import io.github.diegovinascodev.payroll.payrun.PayRunViews.Summary;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Every change answers with the whole month, so the screen always shows what the server worked out. */
@RestController
@RequestMapping("/api/pay-runs")
class PayRunController {

    record OpenRequest(@NotNull YearMonth month) {
    }

    record EntryRequest(@NotNull Long employeeId, @NotNull EntryType type, @NotNull LocalDate day,
            @NotNull @Positive @Digits(integer = 3, fraction = 2) BigDecimal quantity) {
    }

    private final PayRunService service;

    PayRunController(PayRunService service) {
        this.service = service;
    }

    @GetMapping
    List<Summary> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Summary open(@Valid @RequestBody OpenRequest request) {
        return service.open(request.month());
    }

    @GetMapping("/{id}")
    Detail detail(@PathVariable Long id) {
        return service.detail(id);
    }

    @PostMapping("/{id}/entries")
    @ResponseStatus(HttpStatus.CREATED)
    Detail addEntry(@PathVariable Long id, @Valid @RequestBody EntryRequest r) {
        service.addEntry(id, r.employeeId(), new WorkEntry(r.type(), r.day(), r.quantity()));
        return service.detail(id);
    }

    @DeleteMapping("/{id}/entries/{entryId}")
    Detail removeEntry(@PathVariable Long id, @PathVariable Long entryId) {
        service.removeEntry(id, entryId);
        return service.detail(id);
    }

    @PostMapping("/{id}/close")
    Detail close(@PathVariable Long id) {
        service.close(id);
        return service.detail(id);
    }
}
