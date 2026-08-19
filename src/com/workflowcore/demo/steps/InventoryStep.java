package com.workflowcore.demo.steps;

import com.workflowcore.context.ExecutionContext;
import com.workflowcore.model.StepResult;
import com.workflowcore.step.AbstractWorkflowStep;

/**
 * Demo step for warehouse inventory reservation.
 * Reserves stock on execution and releases stock on compensation.
 */
public class InventoryStep extends AbstractWorkflowStep {

    private final String itemId;
    private final int quantity;

    public InventoryStep(String itemId, int quantity) {
        super("InventoryStep");
        this.itemId = itemId;
        this.quantity = quantity;
    }

    @Override
    public StepResult execute(ExecutionContext context) {
        log(String.format("Reserving %d unit(s) of Item '%s' in warehouse stock...", quantity, itemId));

        int currentStock = context.getOrDefault("stock_" + itemId, 10);
        if (currentStock < quantity) {
            return StepResult.failure(String.format("Out of stock for item %s. Requested: %d, Available: %d", itemId, quantity, currentStock));
        }

        context.put("stock_" + itemId, currentStock - quantity);
        context.put("reservationId", "RES-9921");
        context.put("reservedItemId", itemId);
        context.put("reservedQuantity", quantity);

        log(String.format("Inventory reserved successfully! Reserved %dx %s. Remaining Stock: %d [ReservationID: RES-9921]",
                quantity, itemId, currentStock - quantity));
        return StepResult.success("Inventory stock reserved.");
    }

    @Override
    public void compensate(ExecutionContext context) {
        log("Executing Saga Compensation: Restoring inventory stock...");
        String item = context.get("reservedItemId", String.class);
        Integer qty = context.get("reservedQuantity", Integer.class);

        if (item != null && qty != null) {
            int currentStock = context.getOrDefault("stock_" + item, 0);
            int restoredStock = currentStock + qty;
            context.put("stock_" + item, restoredStock);
            context.put("reservationId", null);
            log(String.format("Restored %d unit(s) of %s back to warehouse stock. Current Stock: %d", qty, item, restoredStock));
        } else {
            log("No active inventory reservation found to restore.");
        }
    }
}
