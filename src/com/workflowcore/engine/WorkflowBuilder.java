package com.workflowcore.engine;

import com.workflowcore.step.ParallelStepGroup;
import com.workflowcore.step.WorkflowStep;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Fluent API Builder for constructing {@link Workflow} instances.
 */
public class WorkflowBuilder {

    private String name;
    private final List<WorkflowStep> steps = new ArrayList<>();

    public WorkflowBuilder(String name) {
        this.name = Objects.requireNonNull(name, "Workflow name cannot be null");
    }

    public WorkflowBuilder name(String name) {
        this.name = Objects.requireNonNull(name, "Workflow name cannot be null");
        return this;
    }

    /**
     * Adds a sequential execution step to the workflow pipeline.
     */
    public WorkflowBuilder step(WorkflowStep step) {
        Objects.requireNonNull(step, "WorkflowStep cannot be null");
        steps.add(step);
        return this;
    }

    /**
     * Adds a parallel step group to be executed simultaneously.
     */
    public WorkflowBuilder thenParallel(WorkflowStep... parallelSteps) {
        return thenParallel("ParallelGroup-" + (steps.size() + 1), parallelSteps);
    }

    /**
     * Adds a named parallel step group to be executed simultaneously.
     */
    public WorkflowBuilder thenParallel(String groupName, WorkflowStep... parallelSteps) {
        Objects.requireNonNull(parallelSteps, "Parallel steps array cannot be null");
        if (parallelSteps.length == 0) {
            throw new IllegalArgumentException("Parallel step group must contain at least one step");
        }
        steps.add(new ParallelStepGroup(groupName, Arrays.asList(parallelSteps)));
        return this;
    }

    /**
     * Builds and returns an immutable {@link Workflow} instance.
     */
    public Workflow build() {
        if (steps.isEmpty()) {
            throw new IllegalStateException("Workflow must contain at least one step before building.");
        }
        return new Workflow(name, steps);
    }
}
