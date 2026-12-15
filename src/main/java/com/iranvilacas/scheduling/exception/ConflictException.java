package com.iranvilacas.scheduling.exception;

/** Conflito com o estado atual: horário ocupado, e-mail duplicado, exclusão bloqueada. HTTP 409. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
