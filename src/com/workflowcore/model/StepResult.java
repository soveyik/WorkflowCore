package com.workflowcore.model;

import java.util.Objects;

/**
 * Encapsulates the execution result of a workflow step.
 */
public final class StepResult {
    private final StepStatus status;
    private final String message;
    private final Throwable error;

    private StepResult(StepStatus status, String message, Throwable error) {
        this.status = Objects.requireNonNull(status, "Status cannot be null");
        this.message = message != null ? message : "";
        this.error = error;
    }

    public static StepResult success() {
        return new StepResult(StepStatus.SUCCESS, "Step completed successfully", null);
    }

    public static StepResult success(String message) {
        return new StepResult(StepStatus.SUCCESS, message, null);
    }

    public static StepResult failure(String message) {
        return new StepResult(StepStatus.FAILURE, message, null);
    }

    public static StepResult failure(String message, Throwable error) {
        return new StepResult(StepStatus.FAILURE, message, error);
    }

    public StepStatus getStatus() {
        return status;
    }

    public boolean isSuccess() {
        return status == StepStatus.SUCCESS;
    }

    public String getMessage() {
        return message;
    }

    public Throwable getError() {
        return error;
    }

    @Override
    public String toString() {
        return "StepResult{" +
                "status=" + status +
                ", message='" + message + '\'' +
                (error != null ? ", error=" + error.getMessage() : "") +
                '}';
    }
}
