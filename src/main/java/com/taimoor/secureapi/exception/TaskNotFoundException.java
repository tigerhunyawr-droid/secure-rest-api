package com.taimoor.secureapi.exception;

/** Thrown when a task id does not exist. Mapped to 404 by the handler. */
public class TaskNotFoundException extends RuntimeException {

    public TaskNotFoundException(Long id) {
        super("Task not found with id: " + id);
    }
}
