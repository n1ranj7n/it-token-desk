package com.itdesk.logic;

import java.util.Collections;
import java.util.List;

/** Thrown when user input or a requested action breaks a business rule. */
public class ValidationException extends RuntimeException {
    private final List<String> errors;

    public ValidationException(String message) {
        this(Collections.singletonList(message));
    }

    public ValidationException(List<String> errors) {
        super(String.join("\n", errors));
        this.errors = Collections.unmodifiableList(errors);
    }

    public List<String> getErrors() { return errors; }
}
