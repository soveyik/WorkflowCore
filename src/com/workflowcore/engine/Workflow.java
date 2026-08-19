package com.workflowcore.engine;

import com.workflowcore.step.WorkflowStep;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable definition of a workflow pipeline.
 * Created using {@link WorkflowBuilder}.
 */
public final class Workflow {

    private final String name;
    private final List<WorkflowStep> steps;

    Workflow(String name, List<WorkflowStep> steps) {
        this.name = Objects.requireNonNull(name, "Workflow name cannot be null");
        this.steps = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(steps, "Workflow steps cannot be null")));
    }

    public static WorkflowBuilder builder() {
        return new WorkflowBuilder("DefaultWorkflow");
    }

    public static WorkflowBuilder builder(String name) {
        return new WorkflowBuilder(name);
    }

    public String getName() {
        return name;
    }

    public List<WorkflowStep> getSteps() {
        return steps;
    }
}
