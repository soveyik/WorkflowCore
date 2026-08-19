package com.workflowcore.engine;

import com.workflowcore.context.ExecutionContext;
import com.workflowcore.model.StepResult;
import com.workflowcore.model.WorkflowResult;
import com.workflowcore.model.WorkflowState;
import com.workflowcore.step.WorkflowStep;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

/**
 * Orchestrates step execution in a workflow pipeline and manages stack-based
 * LIFO compensation rollback in accordance with the Saga pattern.
 */
public class SagaOrchestrator {

    public WorkflowResult execute(Workflow workflow) {
        return execute(workflow, new ExecutionContext());
    }

    public WorkflowResult execute(Workflow workflow, ExecutionContext context) {
        Objects.requireNonNull(workflow, "Workflow cannot be null");
        Objects.requireNonNull(context, "ExecutionContext cannot be null");

        WorkflowState currentState = WorkflowState.CREATED;
        System.out.println("--------------------------------------------------------------------");
        System.out.printf("[INFO] SagaOrchestrator - Starting workflow: '%s'%n", workflow.getName());
        System.out.println("--------------------------------------------------------------------");

        if (!currentState.canTransitionTo(WorkflowState.RUNNING)) {
            throw new IllegalStateException("Cannot transition workflow state from " + currentState + " to RUNNING");
        }
        currentState = WorkflowState.RUNNING;
        System.out.printf("[DEBUG] SagaOrchestrator - State transition -> %s%n", currentState);

        Deque<WorkflowStep> compensationStack = new ArrayDeque<>();

        for (int i = 0; i < workflow.getSteps().size(); i++) {
            WorkflowStep step = workflow.getSteps().get(i);
            System.out.printf("[INFO] SagaOrchestrator - Executing step [%d/%d]: %s%n",
                    (i + 1), workflow.getSteps().size(), step.getName());

            StepResult result;
            try {
                result = step.execute(context);
            } catch (Exception e) {
                result = StepResult.failure("Unhandled exception in step: " + e.getMessage(), e);
            }

            if (result.isSuccess()) {
                System.out.printf("[INFO] SagaOrchestrator - Step '%s' completed successfully.%n", step.getName());
                compensationStack.push(step);
            } else {
                System.err.printf("[WARN] SagaOrchestrator - Step '%s' failed: %s%n", step.getName(), result.getMessage());
                return handleSagaRollback(workflow.getName(), step, result, compensationStack, context);
            }
        }

        if (!currentState.canTransitionTo(WorkflowState.COMPLETED)) {
            throw new IllegalStateException("Cannot transition workflow state from " + currentState + " to COMPLETED");
        }
        currentState = WorkflowState.COMPLETED;
        System.out.println("--------------------------------------------------------------------");
        System.out.printf("[INFO] SagaOrchestrator - Workflow '%s' completed successfully. Final state: %s%n",
                workflow.getName(), currentState);
        System.out.println("--------------------------------------------------------------------");

        return new WorkflowResult(workflow.getName(), currentState, context, "Workflow executed successfully.");
    }

    private WorkflowResult handleSagaRollback(
            String workflowName,
            WorkflowStep failedStep,
            StepResult failureResult,
            Deque<WorkflowStep> compensationStack,
            ExecutionContext context) {

        WorkflowState state = WorkflowState.RUNNING;
        if (state.canTransitionTo(WorkflowState.COMPENSATING)) {
            state = WorkflowState.COMPENSATING;
        }

        System.err.println("--------------------------------------------------------------------");
        System.err.printf("[WARN] SagaOrchestrator - Initiating Saga rollback due to failure in [%s]%n", failedStep.getName());
        System.err.printf("[DEBUG] SagaOrchestrator - State transition -> %s%n", state);
        System.err.println("--------------------------------------------------------------------");

        int rollbackCount = 0;
        while (!compensationStack.isEmpty()) {
            WorkflowStep stepToRollback = compensationStack.pop();
            rollbackCount++;
            System.out.printf("[INFO] SagaOrchestrator - Rollback step #%d: Compensating '%s'...%n",
                    rollbackCount, stepToRollback.getName());
            try {
                stepToRollback.compensate(context);
                System.out.printf("[INFO] SagaOrchestrator - Step '%s' compensated successfully.%n", stepToRollback.getName());
            } catch (Exception e) {
                System.err.printf("[ERROR] SagaOrchestrator - Compensation failed for '%s': %s%n",
                        stepToRollback.getName(), e.getMessage());
            }
        }

        if (state.canTransitionTo(WorkflowState.FAILED)) {
            state = WorkflowState.FAILED;
        }

        System.err.println("--------------------------------------------------------------------");
        System.err.printf("[WARN] SagaOrchestrator - Saga rollback completed. Final state: %s%n", state);
        System.err.println("--------------------------------------------------------------------");

        String errorMsg = String.format("Workflow failed at step [%s]: %s", failedStep.getName(), failureResult.getMessage());
        return new WorkflowResult(workflowName, state, context, errorMsg);
    }
}
