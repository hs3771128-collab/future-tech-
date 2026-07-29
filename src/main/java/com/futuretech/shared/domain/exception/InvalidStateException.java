package com.futuretech.shared.domain.exception;

public class InvalidStateException extends DomainException {
    public InvalidStateException(String entityName, String message) {
        super("INVALID_STATE", message);
    }
}
