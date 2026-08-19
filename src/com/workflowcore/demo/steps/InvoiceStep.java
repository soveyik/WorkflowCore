package com.workflowcore.demo.steps;

import com.workflowcore.context.ExecutionContext;
import com.workflowcore.model.StepResult;
import com.workflowcore.step.AbstractWorkflowStep;

/**
 * Demo step for accounting invoice generation.
 * Generates an invoice on execution and voids/cancels it on compensation.
 */
public class InvoiceStep extends AbstractWorkflowStep {

    public InvoiceStep() {
        super("InvoiceStep");
    }

    @Override
    public StepResult execute(ExecutionContext context) {
        log("Generating accounting invoice document...");
        Double amount = context.getOrDefault("paidAmount", 150.0);
        String invoiceNumber = "INV-2026-90210";

        context.put("invoiceNumber", invoiceNumber);
        context.put("invoiceStatus", "ISSUED");

        log(String.format("Invoice generated successfully! Invoice #: %s, Total: $%.2f", invoiceNumber, amount));
        return StepResult.success("Invoice generated.");
    }

    @Override
    public void compensate(ExecutionContext context) {
        log("Executing Saga Compensation: Voiding and cancelling invoice...");
        String invoiceNum = context.get("invoiceNumber", String.class);
        if (invoiceNum != null) {
            context.put("invoiceStatus", "CANCELLED");
            log(String.format("Invoice %s marked as CANCELLED/VOID in financial ledger.", invoiceNum));
        } else {
            log("No active invoice found to cancel.");
        }
    }
}
