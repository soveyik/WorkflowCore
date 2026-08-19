package com.workflowcore.step;

import com.workflowcore.context.ExecutionContext;
import com.workflowcore.model.StepResult;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Composite step executing a set of {@link WorkflowStep} instances concurrently.
 * If any step fails, completed inner steps within the group are compensated.
 */
public class ParallelStepGroup implements WorkflowStep {

    private final String name;
    private final List<WorkflowStep> steps;

    public ParallelStepGroup(String name, List<WorkflowStep> steps) {
        this.name = Objects.requireNonNull(name, "Parallel group name cannot be null");
        this.steps = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(steps, "Steps list cannot be null")));
    }

    public List<WorkflowStep> getSteps() {
        return steps;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public StepResult execute(ExecutionContext context) {
        System.out.printf("[INFO] ParallelStepGroup - [%s] Executing %d parallel branches...%n", name, steps.size());

        ExecutorService executor = Executors.newCachedThreadPool();
        ConcurrentLinkedDeque<WorkflowStep> completedInnerSteps = new ConcurrentLinkedDeque<>();
        List<CompletableFuture<StepResult>> futures = new ArrayList<>();

        try {
            for (WorkflowStep step : steps) {
                CompletableFuture<StepResult> future = CompletableFuture.supplyAsync(() -> {
                    System.out.printf("[DEBUG] ParallelStepGroup - Thread [%s] executing: %s%n",
                            Thread.currentThread().getName(), step.getName());
                    StepResult res = step.execute(context);
                    if (res.isSuccess()) {
                        completedInnerSteps.push(step);
                    }
                    return res;
                }, executor);
                futures.add(future);
            }

            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

            List<String> failures = new ArrayList<>();
            for (CompletableFuture<StepResult> f : futures) {
                StepResult result = f.join();
                if (!result.isSuccess()) {
                    failures.add(result.getMessage());
                }
            }

            if (!failures.isEmpty()) {
                String errorSummary = String.join("; ", failures);
                System.err.printf("[WARN] ParallelStepGroup - [%s] Execution failed: %s%n", name, errorSummary);

                while (!completedInnerSteps.isEmpty()) {
                    WorkflowStep stepToRollback = completedInnerSteps.pop();
                    try {
                        System.out.printf("[INFO] ParallelStepGroup - Rollback completed branch: %s%n", stepToRollback.getName());
                        stepToRollback.compensate(context);
                    } catch (Exception e) {
                        System.err.printf("[ERROR] ParallelStepGroup - Rollback error in %s: %s%n", stepToRollback.getName(), e.getMessage());
                    }
                }

                return StepResult.failure("Parallel group failed: " + errorSummary);
            }

            System.out.printf("[INFO] ParallelStepGroup - [%s] All %d branches completed successfully.%n", name, steps.size());
            return StepResult.success("All parallel steps completed successfully.");

        } catch (Exception e) {
            return StepResult.failure("Parallel group encountered execution exception: " + e.getMessage(), e);
        } finally {
            executor.shutdown();
        }
    }

    @Override
    public void compensate(ExecutionContext context) {
        System.out.printf("[INFO] ParallelStepGroup - [%s] Compensating inner steps in reverse order...%n", name);
        List<WorkflowStep> reversed = new ArrayList<>(steps);
        Collections.reverse(reversed);
        for (WorkflowStep step : reversed) {
            try {
                step.compensate(context);
            } catch (Exception e) {
                System.err.printf("[ERROR] ParallelStepGroup - Error compensating %s: %s%n", step.getName(), e.getMessage());
            }
        }
    }
}
