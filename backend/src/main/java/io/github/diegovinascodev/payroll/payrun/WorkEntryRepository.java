package io.github.diegovinascodev.payroll.payrun;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

interface WorkEntryRepository extends JpaRepository<WorkEntryRow, Long> {

    List<WorkEntryRow> findByPayRunIdOrderByWorkDayAscIdAsc(Long payRunId);
}
