package com.example.abraariqbaloption1inventoryapp;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class InventoryAlgorithms {
    // Classify inventory items by stock status
    private static int classifyStockStatus(int quantity, int threshold) {

        if (quantity == 0) {
            return 0; // Out of stock
        }
        if (quantity > 0 && quantity < threshold) {
            return 1; // Low stock
        }
        return 2; // In stock
    }

    // Check how many units are needed to reach the threshold
    private static int calculateShortage(int quantity, int threshold) {
        return Math.max(0, threshold - quantity);
    }

    // Rank inventory items based on restocking needs
    public static List<InventoryItem> prioritizeRestocking(
            List<InventoryItem> inventoryItems, int threshold) {

        if (threshold <= 0) {
            throw new IllegalArgumentException("Threshold must be greater than zero.");
        }

        List<InventoryItem> prioritizedItems = new ArrayList<>(inventoryItems);
        prioritizedItems.sort((item1, item2) -> {

            // Compare stock status
            int status1 = classifyStockStatus(item1.getQuantity(), threshold);
            int status2 = classifyStockStatus(item2.getQuantity(), threshold);
            int statusComparison = Integer.compare(status1, status2);
            if (statusComparison != 0) {
                return statusComparison;
            }

            // Compare shortage severity
            int shortage1 = calculateShortage(item1.getQuantity(), threshold);
            int shortage2 = calculateShortage(item2.getQuantity(), threshold);
            int shortageComparison = Integer.compare(shortage2, shortage1);
            if (shortageComparison != 0) {
                return shortageComparison;
            }

            // Compare item names alphabetically
            int nameComparison = item1.getName().compareToIgnoreCase(item2.getName());
            if (nameComparison != 0) {
                return nameComparison;
            }

            // Item ID = final tie-breaker
            return Integer.compare(item1.getId(), item2.getId());
        });
        return prioritizedItems;
    }

    // Search By Name
    public static List<InventoryItem> searchByName(List<InventoryItem> inventoryItems, String query) {

        List<InventoryItem> searchResults = new ArrayList<>();
        String searchQuery = query.trim().toLowerCase(Locale.ROOT);

        for (InventoryItem item : inventoryItems) {
            String itemName = item.getName().toLowerCase(Locale.ROOT);
            if (itemName.contains(searchQuery)) {
                searchResults.add(item);
            }
        }
        return searchResults;
    }

    // Sort by Name (A-Z)
    public static List<InventoryItem> sortByName(List<InventoryItem> inventoryItems) {

        List<InventoryItem> sortedItems = new ArrayList<>(inventoryItems);
        sortedItems.sort((item1, item2) -> {
            int nameComparison = item1.getName().compareToIgnoreCase(item2.getName());
            if (nameComparison != 0) {
                return nameComparison;
            }
            return Integer.compare(item1.getId(), item2.getId());
        });
        return sortedItems;
    }

    // Sort by Quantity (Low to High)
    public static List<InventoryItem> sortByQuantityAscending(List<InventoryItem> inventoryItems) {

        List<InventoryItem> sortedItems = new ArrayList<>(inventoryItems);
        sortedItems.sort((item1, item2) -> {
            int quantityComparison = Integer.compare(item1.getQuantity(), item2.getQuantity());
            if (quantityComparison != 0) {
                return quantityComparison;
            }
            int nameComparison = item1.getName().compareToIgnoreCase(item2.getName());
            if (nameComparison != 0) {
                return nameComparison;
            }
            return Integer.compare(item1.getId(), item2.getId());
        });
        return sortedItems;
    }

    // Sort by Quantity (High to Low)
    public static List<InventoryItem> sortByQuantityDescending(List<InventoryItem> inventoryItems) {

        List<InventoryItem> sortedItems = new ArrayList<>(inventoryItems);
        sortedItems.sort((item1, item2) -> {
            int quantityComparison = Integer.compare(item2.getQuantity(), item1.getQuantity());
            if (quantityComparison != 0) {
                return quantityComparison;
            }
            int nameComparison = item1.getName().compareToIgnoreCase(item2.getName());
            if (nameComparison != 0) {
                return nameComparison;
            }
            return Integer.compare(item1.getId(), item2.getId());
        });
        return sortedItems;
    }
}
