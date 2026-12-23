package io.github.diegovinascodev.payroll.payrun;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

interface ClosedPayslipRepository extends JpaRepository<ClosedPayslip, Long> {

    List<ClosedPayslip> findByPayRunIdOrderByFullName(Long payRunId);
}
