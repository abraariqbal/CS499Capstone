package com.example.abraariqbaloption1inventoryapp;

public class InventoryTransaction {
    private final int transactionId;
    private final int warehouseId;
    private final int itemId;
    private final String itemName;
    private final int previousQuantity;
    private final int updatedQuantity;
    private final String operationType;
    private final long timestamp;

    // Initialize a transaction record
    public InventoryTransaction(int transactionId, int warehouseId,
                                int itemId, String itemName,
                                int previousQuantity, int updatedQuantity,
                                String operationType, long timestamp) {

        this.transactionId = transactionId;
        this.warehouseId = warehouseId;
        this.itemId = itemId;
        this.itemName = itemName;
        this.previousQuantity = previousQuantity;
        this.updatedQuantity = updatedQuantity;
        this.operationType = operationType;
        this.timestamp = timestamp;
    }

    // Getter methods for transaction information
    public int getTransactionId() {
        return transactionId;
    }

    public int getWarehouseId() {
        return warehouseId;
    }

    public int getItemId() {
        return itemId;
    }

    public String getItemName() {
        return itemName;
    }

    public int getPreviousQuantity() {
        return previousQuantity;
    }

    public int getUpdatedQuantity() {
        return updatedQuantity;
    }

    public String getOperationType() {
        return operationType;
    }

    public long getTimestamp() {
        return timestamp;
    }
}
