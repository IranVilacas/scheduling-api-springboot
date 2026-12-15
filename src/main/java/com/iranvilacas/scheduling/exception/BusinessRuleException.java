package com.iranvilacas.scheduling.exception;

/** Regra de negócio violada (ex.: agendar no passado, profissional inativo). HTTP 422. */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
