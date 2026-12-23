package io.github.diegovinascodev.payroll.values;

import java.math.BigDecimal;
import java.time.LocalDate;

import io.github.diegovinascodev.payroll.calculation.LegalValues;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "legal_values")
public class LegalValuesRow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private LocalDate validFrom;
    private BigDecimal minimumWage;
    private BigDecimal transportAllowance;
    private BigDecimal monthlyHours;
    private BigDecimal sundaySurcharge;
    private String reasonEn;
    private String reasonEs;

    protected LegalValuesRow() {
    }

    public LegalValues toValues() {
        return new LegalValues(validFrom, minimumWage, transportAllowance, monthlyHours, sundaySurcharge);
    }

    public String getReasonEn() {
        return reasonEn;
    }

    public String getReasonEs() {
        return reasonEs;
    }
}
