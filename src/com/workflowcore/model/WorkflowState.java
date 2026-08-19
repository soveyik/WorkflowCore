package com.workflowcore.model;

/**
 * Enum-based lifecycle state representation for workflows.
 * Implements state transition validation to enforce state machine rules.
 */
public enum WorkflowState {
    CREATED,
    RUNNING,
    COMPLETED,
    COMPENSATING,
    FAILED;

    /**
     * Validates whether a transition from this state to target state is permissible.
     *
     * @param newState target state
     * @return true if valid transition
     */
    public boolean canTransitionTo(WorkflowState newState) {
        if (newState == null) return false;
        return switch (this) {
            case CREATED -> newState == RUNNING;
            case RUNNING -> newState == COMPLETED || newState == COMPENSATING;
            case COMPENSATING -> newState == FAILED;
            case COMPLETED, FAILED -> false; // Terminal states
        };
    }
}
