package com.workflowcore.demo.steps;

import com.workflowcore.context.ExecutionContext;
import com.workflowcore.model.StepResult;
import com.workflowcore.step.AbstractWorkflowStep;

/**
 * Demo step for customer notification (Email/SMS).
 * Sends order confirmation on execution and order cancellation alert on compensation.
 */
public class NotificationStep extends AbstractWorkflowStep {

    private final String recipientEmail;

    public NotificationStep(String recipientEmail) {
        super("NotificationStep");
        this.recipientEmail = recipientEmail;
    }

    @Override
    public StepResult execute(ExecutionContext context) {
        log(String.format("Sending order confirmation email & SMS to '%s'...", recipientEmail));
        context.put("notificationSentTo", recipientEmail);
        context.put("notificationStatus", "DELIVERED");

        log(String.format("Notification sent to %s: 'Your order has been placed successfully!'", recipientEmail));
        return StepResult.success("Confirmation notification sent.");
    }

    @Override
    public void compensate(ExecutionContext context) {
        log(String.format("Executing Saga Compensation: Sending order cancellation notice to '%s'...", recipientEmail));
        context.put("notificationStatus", "CANCELLATION_NOTICE_SENT");
        log(String.format("Alert sent to %s: 'Notice: Your order was cancelled and payments refunded.'", recipientEmail));
    }
}
