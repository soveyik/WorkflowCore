package com.workflowcore.demo.steps;

import com.workflowcore.context.ExecutionContext;
import com.workflowcore.model.StepResult;
import com.workflowcore.step.AbstractWorkflowStep;

/**
 * Demo step for logistics shipping dispatch.
 * Simulates shipping dispatch and can be configured to fail to test Saga rollback.
 */
public class ShippingStep extends AbstractWorkflowStep {

    private final boolean simulateFailure;

    public ShippingStep(boolean simulateFailure) {
        super("ShippingStep");
        this.simulateFailure = simulateFailure;
    }

    @Override
    public StepResult execute(ExecutionContext context) {
        log("Connecting to third-party Shipping Courier API...");

        if (simulateFailure) {
            logError("Dispatch failed! Shipping carrier API returned 503 Service Unavailable (Out of coverage / Service down).");
            return StepResult.failure("Shipping Provider API unreachable: Dispatch failed.");
        }

        String trackingId = "TRK-771920-US";
        context.put("trackingId", trackingId);
        context.put("shippingStatus", "DISPATCHED");

        log(String.format("Package dispatched to courier! Tracking ID: %s", trackingId));
        return StepResult.success("Shipping dispatch completed.");
    }

    @Override
    public void compensate(ExecutionContext context) {
        log("Executing Saga Compensation: Recalling shipping courier dispatch...");
        String trackingId = context.get("trackingId", String.class);
        if (trackingId != null) {
            context.put("shippingStatus", "RECALLED");
            log(String.format("Delivery recalled for tracking ID: %s", trackingId));
        } else {
            log("No active shipping tracking ID to recall.");
        }
    }
}
