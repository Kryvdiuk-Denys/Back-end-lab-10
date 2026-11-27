package com.coworking.booking;

public class WorkspaceCircuitOpenException extends RuntimeException {

    public WorkspaceCircuitOpenException(String message, Throwable cause) {
        super(message, cause);
    }
}
