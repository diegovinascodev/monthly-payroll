package io.github.diegovinascodev.payroll.values;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

import io.github.diegovinascodev.payroll.calculation.LegalValues;

@RestController
@RequestMapping("/api/legal-values")
class LegalValuesController {

    record LegalValuesResponse(@JsonUnwrapped LegalValues values, String reasonEn, String reasonEs) {
    }

    private final LegalValuesRepository repository;

    LegalValuesController(LegalValuesRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    List<LegalValuesResponse> list() {
        return repository.findAllByOrderByValidFrom().stream()
                .map(row -> new LegalValuesResponse(row.toValues(), row.getReasonEn(), row.getReasonEs()))
                .toList();
    }
}
