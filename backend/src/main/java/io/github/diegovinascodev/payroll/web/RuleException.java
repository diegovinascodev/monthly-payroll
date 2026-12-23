package io.github.diegovinascodev.payroll.web;

import org.springframework.http.HttpStatus;

/** A business rule said no. The code is what the screen translates for the person. */
public class RuleException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    private RuleException(HttpStatus status, String code) {
        super(code);
        this.status = status;
        this.code = code;
    }

    public static RuleException notFound(String code) {
        return new RuleException(HttpStatus.NOT_FOUND, code);
    }

    public static RuleException conflict(String code) {
        return new RuleException(HttpStatus.CONFLICT, code);
    }

    public static RuleException invalid(String code) {
        return new RuleException(HttpStatus.UNPROCESSABLE_ENTITY, code);
    }

    HttpStatus status() {
        return status;
    }

    String code() {
        return code;
    }
}
