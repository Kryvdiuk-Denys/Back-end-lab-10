package com.coworking.booking;

public class WorkspaceRequestFailedException extends RuntimeException {

    public WorkspaceRequestFailedException(String message, Throwable cause) {
        super(message, cause);
    }
}
