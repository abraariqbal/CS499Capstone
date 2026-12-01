package com.example.abraariqbaloption1inventoryapp;
import org.junit.Test;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class InventoryAlgorithmsTest {

    // Confirm case-insensitive searching
    @Test
    public void searchByName_isCaseInsensitive() {
        List<InventoryItem> items = Arrays.asList(
                new InventoryItem(1, "Tennis Balls", 20),
                new InventoryItem(2, "Cat Treats", 10),
                new InventoryItem(3, "Basketballs", 5)
        );

        List<InventoryItem> results =
                InventoryAlgorithms.searchByName(items, "tennis");
        assertEquals(1, results.size());
        assertEquals("Tennis Balls", results.get(0).getName());
    }

    // Confirm partial-name searching
    @Test
    public void searchByName_supportsPartialMatches() {
        List<InventoryItem> items = Arrays.asList(
                new InventoryItem(1, "Tennis Balls", 20),
                new InventoryItem(2, "Basketballs", 5),
                new InventoryItem(3, "Cat Treats", 10)
        );

        List<InventoryItem> results =
                InventoryAlgorithms.searchByName(items, "ball");
        assertEquals(2, results.size());
        assertEquals("Tennis Balls", results.get(0).getName());
        assertEquals("Basketballs", results.get(1).getName());
    }

    // Confirm searching with no matches
    @Test
    public void searchByName_returnsEmptyWhenNoMatch() {
        List<InventoryItem> items = Arrays.asList(
                new InventoryItem(1, "Apples", 10),
                new InventoryItem(2, "Beans", 5)

        );
        List<InventoryItem> results =
                InventoryAlgorithms.searchByName(items, "xyz");
        assertTrue(results.isEmpty());
    }

    // Confirm A-Z sorting
    @Test
    public void sortByName_sortsAlphabetically() {
        List<InventoryItem> items = Arrays.asList(
                new InventoryItem(1, "Tennis Balls", 20),
                new InventoryItem(2, "Beans", 5),
                new InventoryItem(3, "Apples", 10)
        );

        List<InventoryItem> results =
                InventoryAlgorithms.sortByName(items);
        assertEquals("Apples", results.get(0).getName());
        assertEquals("Beans", results.get(1).getName());
        assertEquals("Tennis Balls", results.get(2).getName());
    }

    // Confirm ascending sorting
    @Test
    public void sortByQuantityAscending_sortsLowestFirst() {
        List<InventoryItem> items = Arrays.asList(
                new InventoryItem(1, "Apples", 20),
                new InventoryItem(2, "Beans", 2),
                new InventoryItem(3, "Cat Treats", 10)
        );

        List<InventoryItem> results =
                InventoryAlgorithms.sortByQuantityAscending(items);
        assertEquals("Beans", results.get(0).getName());
        assertEquals("Cat Treats", results.get(1).getName());
        assertEquals("Apples", results.get(2).getName());
    }

    // Confirm descending sorting
    @Test
    public void sortByQuantityDescending_sortsHighestFirst() {
        List<InventoryItem> items = Arrays.asList(
                new InventoryItem(1, "Apples", 20),
                new InventoryItem(2, "Beans", 2),
                new InventoryItem(3, "Cat Treats", 10)
        );

        List<InventoryItem> results =
                InventoryAlgorithms.sortByQuantityDescending(items);
        assertEquals("Apples", results.get(0).getName());
        assertEquals("Cat Treats", results.get(1).getName());
        assertEquals("Beans", results.get(2).getName());
    }

    // Confirm restocking status priority
    @Test
    public void prioritizeRestocking_sortsByStockStatus() {
        List<InventoryItem> items = Arrays.asList(
                new InventoryItem(1, "Apples", 20),
                new InventoryItem(2, "Beans", 2),
                new InventoryItem(3, "Tennis Balls", 0)
        );

        List<InventoryItem> results =
                InventoryAlgorithms.prioritizeRestocking(items, 5);
        assertEquals("Tennis Balls", results.get(0).getName());
        assertEquals("Beans", results.get(1).getName());
        assertEquals("Apples", results.get(2).getName());
    }

    // Confirm shortage severity works
    @Test
    public void prioritizeRestocking_sortsByShortageSeverity() {
        List<InventoryItem> items = Arrays.asList(
                new InventoryItem(1, "Apples", 4),
                new InventoryItem(2, "Beans", 1),
                new InventoryItem(3, "Cat Treats", 3)
        );

        List<InventoryItem> results =
                InventoryAlgorithms.prioritizeRestocking(items, 5);
        assertEquals("Beans", results.get(0).getName());
        assertEquals("Cat Treats", results.get(1).getName());
        assertEquals("Apples", results.get(2).getName());
    }

    // Confirm empty inventory handling
    @Test
    public void algorithms_handleEmptyInventory() {
        List<InventoryItem> items = new ArrayList<>();
        assertTrue(InventoryAlgorithms.searchByName(items, "test").isEmpty());
        assertTrue(InventoryAlgorithms.sortByName(items).isEmpty());
        assertTrue(InventoryAlgorithms.sortByQuantityAscending(items).isEmpty());
        assertTrue(InventoryAlgorithms.sortByQuantityDescending(items).isEmpty());
        assertTrue(InventoryAlgorithms.prioritizeRestocking(items, 5).isEmpty());
    }

    // Confirm invalid threshold handling
    @Test(expected = IllegalArgumentException.class)
    public void prioritizeRestocking_rejectsInvalidThreshold() {
        List<InventoryItem> items = Arrays.asList(
                new InventoryItem(1, "Apples", 10)
        );
        InventoryAlgorithms.prioritizeRestocking(items, 0);
    }

    // Confirm alphabetical and ID tie-breaking for equal shortages
    @Test
    public void prioritizeRestocking_handlesEqualShortages() {
        List<InventoryItem> items = Arrays.asList(
                new InventoryItem(3, "Tennis Balls", 2),
                new InventoryItem(4, "Apples", 2),
                new InventoryItem(2, "Beans", 2),
                new InventoryItem(5, "Apples", 2)
        );

        List<InventoryItem> results =
                InventoryAlgorithms.prioritizeRestocking(items, 5);

        assertEquals("Apples", results.get(0).getName());
        assertEquals("Apples", results.get(1).getName());
        assertEquals("Beans", results.get(2).getName());
        assertEquals("Tennis Balls", results.get(3).getName());

        assertEquals(4, results.get(0).getId());
        assertEquals(5, results.get(1).getId());
    }

    // Evaluate restocking algorithm performance with different inventory sizes
    @Test
    public void prioritizeRestocking_performanceTest() {

        int[] inventorySizes = {10, 100, 1000};
        for (int size : inventorySizes) {
            List<InventoryItem> items = new ArrayList<>();

            for (int i = 0; i < size; i++) {
                items.add(new InventoryItem(
                        i + 1,
                        "Item " + i,
                        i % 10
                ));
            }

            // Check how long restocking prioritization takes
            long startTime = System.nanoTime();
            List<InventoryItem> results =
                    InventoryAlgorithms.prioritizeRestocking(items, 5);
            long endTime = System.nanoTime();

            double executionTimeMs =
                    (endTime - startTime) / 1_000_000.0;

            assertEquals(size, results.size());

            System.out.println(
                    "Inventory Size: " + size + " | Execution Time: " + executionTimeMs + " ms"
            );
        }
    }
}
