package com.workflowcore.model;

import com.workflowcore.context.ExecutionContext;
import java.util.Objects;

/**
 * Summary container detailing the final status, context state, and message of a workflow execution.
 */
public final class WorkflowResult {
    private final String workflowName;
    private final WorkflowState finalState;
    private final ExecutionContext context;
    private final String summaryMessage;

    public WorkflowResult(String workflowName, WorkflowState finalState, ExecutionContext context, String summaryMessage) {
        this.workflowName = Objects.requireNonNull(workflowName, "Workflow name cannot be null");
        this.finalState = Objects.requireNonNull(finalState, "Final state cannot be null");
        this.context = Objects.requireNonNull(context, "Context cannot be null");
        this.summaryMessage = summaryMessage != null ? summaryMessage : "";
    }

    public String getWorkflowName() {
        return workflowName;
    }

    public WorkflowState getFinalState() {
        return finalState;
    }

    public boolean isSuccess() {
        return finalState == WorkflowState.COMPLETED;
    }

    public ExecutionContext getContext() {
        return context;
    }

    public String getSummaryMessage() {
        return summaryMessage;
    }

    @Override
    public String toString() {
        return String.format("WorkflowResult[name='%s', state=%s, message='%s', contextSnapshot=%s]",
                workflowName, finalState, summaryMessage, context.snapshot());
    }
}
