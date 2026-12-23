package io.github.diegovinascodev.payroll.values;

import java.util.List;

import org.springframework.data.repository.Repository;

/** Read only: these values change through Liquibase, so every change is reviewed and can be undone. */
public interface LegalValuesRepository extends Repository<LegalValuesRow, Long> {

    List<LegalValuesRow> findAllByOrderByValidFrom();
}
