package com.futuretech.auth.domain.exception;

public class EntityAlreadyExistsException extends RuntimeException {
    public EntityAlreadyExistsException(String message) {
        super(message);
    }

    public static EntityAlreadyExistsException username(String username) {
        return new EntityAlreadyExistsException("Username already exists: " + username);
    }

    public static EntityAlreadyExistsException email(String email) {
        return new EntityAlreadyExistsException("Email already exists: " + email);
    }

    public static EntityAlreadyExistsException role(String name) {
        return new EntityAlreadyExistsException("Role already exists: " + name);
    }

    public static EntityAlreadyExistsException authority(String name) {
        return new EntityAlreadyExistsException("Authority already exists: " + name);
    }
}
