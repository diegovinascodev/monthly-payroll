package io.github.diegovinascodev.payroll.payrun;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

interface PayRunRepository extends JpaRepository<PayRun, Long> {

    List<PayRun> findAllByOrderByFirstDayDesc();

    boolean existsByFirstDay(LocalDate firstDay);

    /** Locks the row, so nobody can add hours to a month that somebody else is closing. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PayRun p where p.id = :id")
    Optional<PayRun> findForChange(Long id);
}
