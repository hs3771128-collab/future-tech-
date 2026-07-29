package com.futuretech.support.domain.exception;

import com.futuretech.shared.domain.exception.DomainException;

public class InvalidTicketStateException extends DomainException {
    public InvalidTicketStateException(String message) {
        super("INVALID_TICKET_STATE", message);
    }
}
