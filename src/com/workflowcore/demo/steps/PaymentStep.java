package com.workflowcore.demo.steps;

import com.workflowcore.context.ExecutionContext;
import com.workflowcore.model.StepResult;
import com.workflowcore.step.AbstractWorkflowStep;

/**
 * Demo step for payment processing.
 * Deducts funds during execution and refunds during compensation.
 */
public class PaymentStep extends AbstractWorkflowStep {

    private final double amount;

    public PaymentStep(double amount) {
        super("PaymentStep");
        this.amount = amount;
    }

    @Override
    public StepResult execute(ExecutionContext context) {
        log(String.format("Processing customer payment of $%.2f...", amount));

        double initialBalance = context.getOrDefault("customerBalance", 500.0);
        if (initialBalance < amount) {
            return StepResult.failure(String.format("Insufficient funds. Required: $%.2f, Available: $%.2f", amount, initialBalance));
        }

        double newBalance = initialBalance - amount;
        context.put("customerBalance", newBalance);
        context.put("paymentId", "PAY-88301");
        context.put("paidAmount", amount);

        log(String.format("Payment approved! $%.2f charged. Remaining customer balance: $%.2f [PaymentID: PAY-88301]", amount, newBalance));
        return StepResult.success("Payment processed successfully.");
    }

    @Override
    public void compensate(ExecutionContext context) {
        log("Executing Saga Compensation: Refunding payment...");
        String paymentId = context.get("paymentId", String.class);
        Double paidAmount = context.get("paidAmount", Double.class);
        Double currentBalance = context.getOrDefault("customerBalance", 0.0);

        if (paidAmount != null) {
            double restoredBalance = currentBalance + paidAmount;
            context.put("customerBalance", restoredBalance);
            context.put("paymentId", null);
            log(String.format("Refund completed for %s ($%.2f refunded). Restored customer balance: $%.2f",
                    paymentId, paidAmount, restoredBalance));
        } else {
            log("No prior payment record found to refund.");
        }
    }
}
