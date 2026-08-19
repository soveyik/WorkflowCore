package com.workflowcore.step;

import com.workflowcore.context.ExecutionContext;
import com.workflowcore.model.StepResult;

/**
 * Core interface for workflow steps.
 * Implements the Saga pattern contract: each step must define its forward execution logic
 * as well as its compensating rollback logic.
 */
public interface WorkflowStep {

    /**
     * Executes the main business logic of the step.
     *
     * @param context shared workflow execution context
     * @return StepResult indicating success or failure
     */
    StepResult execute(ExecutionContext context);

    /**
     * Reverts changes made by this step if a subsequent step fails in the Saga workflow.
     *
     * @param context shared workflow execution context
     */
    void compensate(ExecutionContext context);

    /**
     * Returns a human-readable identifier for the step.
     */
    String getName();
}
