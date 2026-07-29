package com.futuretech.shared.domain.exception;

public class EntityNotFoundException extends DomainException {
    public EntityNotFoundException(String entityName, Object id) {
        super("ENTITY_NOT_FOUND", entityName + " not found with id: " + id);
    }

    public EntityNotFoundException(String entityName, String message) {
        super("ENTITY_NOT_FOUND", message);
    }
}
