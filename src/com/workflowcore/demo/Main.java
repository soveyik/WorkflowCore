package com.workflowcore.demo;

import com.workflowcore.context.ExecutionContext;
import com.workflowcore.demo.steps.*;
import com.workflowcore.engine.SagaOrchestrator;
import com.workflowcore.engine.Workflow;
import com.workflowcore.model.WorkflowResult;

/**
 * Runner simulation for WorkflowCore engine.
 */
public class Main {

    public static void main(String[] args) {
        System.out.println("====================================================================");
        System.out.println("            WORKFLOW CORE / SAGA FLOW DEMO RUNNER                   ");
        System.out.println("====================================================================");

        SagaOrchestrator orchestrator = new SagaOrchestrator();

        // -----------------------------------------------------------------
        // SCENARIO 1: Successful Order Pipeline Execution
        // -----------------------------------------------------------------
        System.out.println("\n--- SCENARIO 1: SUCCESSFUL PIPELINE ---");

        ExecutionContext context1 = new ExecutionContext();
        context1.put("customerBalance", 500.0);
        context1.put("stock_LAPTOP-PRO-15", 10);

        System.out.println("Initial Context:");
        System.out.println("  Customer Balance : $" + context1.get("customerBalance", Double.class));
        System.out.println("  Laptop Stock     : " + context1.get("stock_LAPTOP-PRO-15", Integer.class));

        Workflow successWorkflow = Workflow.builder("E-Commerce Order Pipeline (Success)")
                .step(new PaymentStep(150.00))
                .step(new InventoryStep("LAPTOP-PRO-15", 1))
                .thenParallel("Parallel-Billing-Notification",
                        new InvoiceStep(),
                        new NotificationStep("alice@example.com")
                )
                .step(new ShippingStep(false))
                .build();

        WorkflowResult result1 = orchestrator.execute(successWorkflow, context1);

        System.out.println("\nScenario 1 Summary:");
        System.out.println("  Final State   : " + result1.getFinalState());
        System.out.println("  Success       : " + result1.isSuccess());
        System.out.println("  Final Balance : $" + context1.get("customerBalance", Double.class));
        System.out.println("  Final Stock   : " + context1.get("stock_LAPTOP-PRO-15", Integer.class));
        System.out.println("  Invoice Status: " + context1.get("invoiceStatus", String.class));
        System.out.println("  Tracking ID   : " + context1.get("trackingId", String.class));


        // -----------------------------------------------------------------
        // SCENARIO 2: Failed Workflow Triggering Saga Compensation
        // -----------------------------------------------------------------
        System.out.println("\n\n--- SCENARIO 2: FAILURE & SAGA ROLLBACK ---");

        ExecutionContext context2 = new ExecutionContext();
        context2.put("customerBalance", 500.0);
        context2.put("stock_LAPTOP-PRO-15", 10);

        System.out.println("Initial Context:");
        System.out.println("  Customer Balance : $" + context2.get("customerBalance", Double.class));
        System.out.println("  Laptop Stock     : " + context2.get("stock_LAPTOP-PRO-15", Integer.class));

        Workflow failureWorkflow = Workflow.builder("E-Commerce Order Pipeline (Failure & Rollback)")
                .step(new PaymentStep(150.00))
                .step(new InventoryStep("LAPTOP-PRO-15", 1))
                .thenParallel("Parallel-Billing-Notification",
                        new InvoiceStep(),
                        new NotificationStep("bob@example.com")
                )
                .step(new ShippingStep(true))
                .build();

        WorkflowResult result2 = orchestrator.execute(failureWorkflow, context2);

        System.out.println("\nScenario 2 Summary:");
        System.out.println("  Final State     : " + result2.getFinalState());
        System.out.println("  Success         : " + result2.isSuccess());
        System.out.println("  Error Message   : " + result2.getSummaryMessage());
        System.out.println("  Restored Balance: $" + context2.get("customerBalance", Double.class));
        System.out.println("  Restored Stock  : " + context2.get("stock_LAPTOP-PRO-15", Integer.class));
        System.out.println("  Invoice Status  : " + context2.get("invoiceStatus", String.class));
        System.out.println("  Notif Status    : " + context2.get("notificationStatus", String.class));

        System.out.println("\n====================================================================");
        System.out.println("                     DEMO RUN COMPLETED                             ");
        System.out.println("====================================================================");
    }
}
