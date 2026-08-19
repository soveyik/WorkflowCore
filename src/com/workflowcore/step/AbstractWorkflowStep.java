package com.workflowcore.step;

import java.util.Objects;

/**
 * Abstract base class for concrete workflow steps.
 * Provides standard step naming and logging formatting.
 */
public abstract class AbstractWorkflowStep implements WorkflowStep {

    private final String name;

    protected AbstractWorkflowStep(String name) {
        this.name = Objects.requireNonNull(name, "Step name cannot be null");
    }

    @Override
    public String getName() {
        return name;
    }

    protected void log(String message) {
        System.out.printf("[%s] %s%n", name, message);
    }

    protected void logError(String message) {
        System.err.printf("[%s] ERROR: %s%n", name, message);
    }

    @Override
    public String toString() {
        return "WorkflowStep{" + name + "}";
    }
}
