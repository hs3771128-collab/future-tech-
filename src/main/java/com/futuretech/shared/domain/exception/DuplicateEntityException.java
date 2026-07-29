package com.futuretech.shared.domain.exception;

public class DuplicateEntityException extends DomainException {
    public DuplicateEntityException(String entityName, String message) {
        super("DUPLICATE_ENTITY", message);
    }
}
