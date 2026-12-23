package io.github.diegovinascodev.payroll.web;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import io.github.diegovinascodev.payroll.calculation.NoValuesInForceException;

@RestControllerAdvice
class ErrorHandler {

    @ExceptionHandler
    ProblemDetail ruleBroken(RuleException e) {
        return problem(e.status(), e.code());
    }

    @ExceptionHandler
    ProblemDetail noValues(NoValuesInForceException e) {
        ProblemDetail problem = problem(HttpStatus.UNPROCESSABLE_ENTITY, "NO_LEGAL_VALUES");
        problem.setDetail(e.getMessage());
        return problem;
    }

    /** Two people saved the same thing at once and the database kept only the first one. */
    @ExceptionHandler
    ProblemDetail alreadySaved(DataIntegrityViolationException e) {
        return problem(HttpStatus.CONFLICT, "ALREADY_SAVED");
    }

    private static ProblemDetail problem(HttpStatus status, String code) {
        ProblemDetail problem = ProblemDetail.forStatus(status);
        problem.setProperty("code", code);
        return problem;
    }
}
