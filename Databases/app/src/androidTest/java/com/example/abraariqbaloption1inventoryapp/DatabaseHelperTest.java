package com.example.abraariqbaloption1inventoryapp;

import android.content.Context;
import android.database.Cursor;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Before;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.ArrayList;
import static org.junit.Assert.*;
import android.database.sqlite.SQLiteDatabase;

@RunWith(AndroidJUnit4.class)
public class DatabaseHelperTest {

    private Context context;
    private DatabaseHelper dbHelper;
    private SessionManager sessionManager;
    private int userId;
    private static final String TEST_DATABASE = "InventoryApp_Test.db";

    // Prepare isolated test database and session
    @Before
    public void setUp() {

        context = InstrumentationRegistry.getInstrumentation()
                .getTargetContext();

        context.deleteDatabase(TEST_DATABASE);

        sessionManager = new SessionManager(context, "WarehouseSession_Test");
        sessionManager.clearSession();

        dbHelper = new DatabaseHelper(context, TEST_DATABASE, sessionManager);

        assertTrue(dbHelper.createUser("TestWarehouse", "TestPassword"));
        userId = dbHelper.getUserId("TestWarehouse");
        sessionManager.saveSession(userId);
    }

    // Clean up test data
    @After
    public void close() {

        if (sessionManager != null) {
            sessionManager.clearSession();
        }

        if (dbHelper != null) {
            dbHelper.close();
        }

        if (context != null) {
            context.deleteDatabase(TEST_DATABASE);
        }
    }

    // Test successful inventory transactions
    @Test
    public void testSuccessfulTransactions() {

        assertTrue(dbHelper.addItem(userId, "Test", 50));
        int itemId;

        try (Cursor cursor = dbHelper.getAllItems(userId)) {
            assertTrue(cursor.moveToFirst());
            itemId = cursor.getInt(cursor.getColumnIndexOrThrow("id"));
        }

        assertTrue(dbHelper.updateItemQuantity(itemId, userId, 35));
        assertTrue(dbHelper.deleteItem(itemId, userId));

        ArrayList<InventoryTransaction> history =
                dbHelper.getTransactionHistory(userId);

        assertEquals(3, history.size());
        assertEquals("ADD", history.get(2).getOperationType());
        assertEquals(50, history.get(2).getUpdatedQuantity());
        assertEquals("UPDATE", history.get(1).getOperationType());
        assertEquals(50, history.get(1).getPreviousQuantity());
        assertEquals(35, history.get(1).getUpdatedQuantity());
        assertEquals("DELETE", history.get(0).getOperationType());
        assertEquals(35, history.get(0).getPreviousQuantity());
        assertEquals(0, history.get(0).getUpdatedQuantity());
    }

    // Test failed inventory updates
    @Test
    public void testFailedUpdates() {

        assertTrue(dbHelper.addItem(userId, "Test Item", 20));

        int itemId;

        try (Cursor cursor = dbHelper.getAllItems(userId)) {
            assertTrue(cursor.moveToFirst());
            itemId = cursor.getInt(cursor.getColumnIndexOrThrow("id"));
        }

        // Try to update an item with a negative quantity
        assertFalse(dbHelper.updateItemQuantity(itemId, userId, -5));

        // Try to update an item that doesn't exist
        assertFalse(dbHelper.updateItemQuantity(Integer.MAX_VALUE, userId, 35));

        // Confirm the original quantity remains unchanged
        try (Cursor cursor = dbHelper.getAllItems(userId)) {
            assertTrue(cursor.moveToFirst());
            assertEquals(20, cursor.getInt(
                    cursor.getColumnIndexOrThrow("quantity")));
        }

        // Make sure failed updates did not create transaction records
        assertEquals(1, dbHelper.getTransactionHistory(userId).size());
    }

    // Test rollback when transaction logging fails
    @Test
    public void testTransactionRollback() {

        assertTrue(dbHelper.addItem(userId, "Test", 20));

        int itemId;

        try (Cursor cursor = dbHelper.getAllItems(userId)) {
            assertTrue(cursor.moveToFirst());
            itemId = cursor.getInt(cursor.getColumnIndexOrThrow("id"));
        }

        // Force transaction history insertion to fail
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        db.execSQL("CREATE TRIGGER force_failure " +
                "BEFORE INSERT ON inventory_transactions " +
                "BEGIN SELECT RAISE(ABORT, 'Forced failure'); END;");

        // Try a valid quantity update
        assertFalse(dbHelper.updateItemQuantity(itemId, userId, 35));

        // Verify the original quantity was restored
        try (Cursor cursor = dbHelper.getAllItems(userId)) {
            assertTrue(cursor.moveToFirst());
            assertEquals(20, cursor.getInt(
                    cursor.getColumnIndexOrThrow("quantity")));
        }

        // Confirm no additional transaction record was created
        assertEquals(1, dbHelper.getTransactionHistory(userId).size());
    }

    // Test database migration
    @Test
    public void testDatabaseMigration() {

        dbHelper.close();
        context.deleteDatabase(TEST_DATABASE);

        // Create Version 2 database
        try (SQLiteDatabase oldDb = SQLiteDatabase.openOrCreateDatabase(
                context.getDatabasePath(TEST_DATABASE), null)) {

            oldDb.execSQL("CREATE TABLE users (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "username TEXT UNIQUE NOT NULL, " +
                    "password TEXT NOT NULL)");

            oldDb.execSQL("CREATE TABLE inventory (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "user_id INTEGER NOT NULL, " +
                    "item_name TEXT NOT NULL, " +
                    "quantity INTEGER NOT NULL DEFAULT 0 CHECK(quantity >= 0), " +
                    "FOREIGN KEY(user_id) REFERENCES users(id))");

            // Insert existing warehouse and inventory data
            oldDb.execSQL("INSERT INTO users VALUES " +
                    "(1, 'OldWarehouse', 'OldPassword')");

            oldDb.execSQL("INSERT INTO inventory VALUES " +
                    "(1, 1, 'Test Item', 20)");

            oldDb.setVersion(2);
        }

        // Open database and trigger migration
        dbHelper = new DatabaseHelper(context, TEST_DATABASE, sessionManager);
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        assertEquals(3, db.getVersion());

        // Confirm existing account and password
        assertEquals(1, dbHelper.getUserId("OldWarehouse"));
        assertTrue(dbHelper.checkLogin("OldWarehouse", "OldPassword"));

        // Verify password was properly migrated
        try (Cursor cursor = db.rawQuery(
                "SELECT password, password_salt, password_iterations FROM users",
                null)) {

            assertTrue(cursor.moveToFirst());
            assertNotEquals("OldPassword", cursor.getString(0));
            assertFalse(cursor.getString(1).isEmpty());
            assertEquals(PasswordHasher.ITERATIONS, cursor.getInt(2));
        }

        // Confirm existing inventory was preserved
        sessionManager.saveSession(1);

        try (Cursor cursor = dbHelper.getAllItems(1)) {
            assertTrue(cursor.moveToFirst());
            assertEquals("Test Item", cursor.getString(
                    cursor.getColumnIndexOrThrow("item_name")));
            assertEquals(20, cursor.getInt(
                    cursor.getColumnIndexOrThrow("quantity")));
        }

        // Confirm transaction history is available after migration
        assertTrue(dbHelper.updateItemQuantity(1, 1, 35));
        assertEquals(1, dbHelper.getTransactionHistory(1).size());
    }

    // Test unauthorized access to another warehouse
    @Test
    public void testUnauthorizedHistoryAccess() {

        // Create transaction for the first warehouse
        assertTrue(dbHelper.addItem(userId, "Test Item", 40));
        assertEquals(1, dbHelper.getTransactionHistory(userId).size());

        // Create second warehouse account
        assertTrue(dbHelper.createUser("SecondWarehouse", "TestPassword"));

        int secondUserId = dbHelper.getUserId("SecondWarehouse");
        assertTrue(secondUserId > 0);

        // Authenticate as second warehouse
        sessionManager.saveSession(secondUserId);

        // Try to access first warehouse's history
        assertTrue(dbHelper.getTransactionHistory(userId).isEmpty());

        // Return to first warehouse and confirm history still exists
        sessionManager.saveSession(userId);
        assertEquals(1, dbHelper.getTransactionHistory(userId).size());
    }
}