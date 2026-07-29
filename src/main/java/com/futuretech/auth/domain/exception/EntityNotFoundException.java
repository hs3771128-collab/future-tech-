package com.futuretech.auth.domain.exception;

public class EntityNotFoundException extends RuntimeException {
    public EntityNotFoundException(String message) {
        super(message);
    }

    public static EntityNotFoundException role(String id) {
        return new EntityNotFoundException("Role not found: " + id);
    }

    public static EntityNotFoundException authority(String id) {
        return new EntityNotFoundException("Authority not found: " + id);
    }

    public static EntityNotFoundException defaultRole(String name) {
        return new EntityNotFoundException("Default role " + name + " not found. Contact administrator.");
    }
}
