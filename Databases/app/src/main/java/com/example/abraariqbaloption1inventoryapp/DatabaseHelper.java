package com.example.abraariqbaloption1inventoryapp;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.SQLException;
import java.util.ArrayList;
import java.security.GeneralSecurityException;

public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "InventoryApp.db";
    private static final int DATABASE_VERSION = 3;
    private static final String TABLE_USERS = "users";
    private static final String TABLE_INVENTORY = "inventory";
    private static final String TABLE_TRANSACTIONS = "inventory_transactions";
    private final SessionManager sessionManager;

    public DatabaseHelper(Context context) {
        this(context, DATABASE_NAME, new SessionManager(context.getApplicationContext()));
    }

    // Constructor for isolated database testing
    DatabaseHelper(Context context, String databaseName, SessionManager sessionManager) {
        super(context, databaseName, null, DATABASE_VERSION);
        this.sessionManager = sessionManager;
    }

    // Verify warehouse authorization and account existence
    private boolean isAuthorizedWarehouse(int userId) {
        if (userId <= 0 || sessionManager.getUserId() != userId) {
            return false;
        }

        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{"id"},
                "id = ?",
                new String[]{String.valueOf(userId)},
                null,
                null,
                null)) {

            return cursor.moveToFirst();

        } catch (SQLException e) {
            return false;
        }
    }

    // Enable foreign key to keep database integrity
    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Create table that stores warehouse accounts
        String createUsersTable = "CREATE TABLE " + TABLE_USERS + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "username TEXT UNIQUE NOT NULL, " +
                "password TEXT NOT NULL, " +
                "password_salt TEXT NOT NULL, " +
                "password_iterations INTEGER NOT NULL " +
                "CHECK(password_iterations > 0))";

        // Create table that stores inventory items for each warehouse
        String createInventoryTable = "CREATE TABLE " + TABLE_INVENTORY + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER NOT NULL, " +
                "item_name TEXT NOT NULL, " +
                "quantity INTEGER NOT NULL DEFAULT 0 CHECK(quantity >= 0), " +
                "FOREIGN KEY(user_id) REFERENCES " + TABLE_USERS + "(id))";
        db.execSQL(createUsersTable);
        db.execSQL(createInventoryTable);
        createTransactionTable(db);
        createTransactionIndex(db);
    }

    // Create table that stores historical inventory transactions
    private void createTransactionTable(SQLiteDatabase db) {
        String createTransactionsTable = "CREATE TABLE IF NOT EXISTS " +
                TABLE_TRANSACTIONS + " (" +
                "transaction_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "warehouse_id INTEGER NOT NULL, " +
                "item_id INTEGER NOT NULL, " +
                "item_name TEXT NOT NULL, " +
                "previous_quantity INTEGER NOT NULL CHECK(previous_quantity >= 0), " +
                "updated_quantity INTEGER NOT NULL CHECK(updated_quantity >= 0), " +
                "operation_type TEXT NOT NULL " +
                "CHECK(operation_type IN ('ADD', 'UPDATE', 'DELETE')), " +
                "timestamp INTEGER NOT NULL)";

        db.execSQL(createTransactionsTable);
    }

    // Create index to improve warehouse transaction history queries
    private void createTransactionIndex(SQLiteDatabase db) {
        String createIndex = "CREATE INDEX IF NOT EXISTS " +
                "idx_transaction_warehouse_timestamp ON " +
                TABLE_TRANSACTIONS + " (warehouse_id, timestamp)";

        db.execSQL(createIndex);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Migrate existing databases from Version 2 to Version 3
        if (oldVersion == 2 && newVersion == 3) {

            // Add password salt column to existing users table
            db.execSQL("ALTER TABLE " + TABLE_USERS +
                    " ADD COLUMN password_salt TEXT NOT NULL DEFAULT ''");

            // Add password iteration count column
            db.execSQL("ALTER TABLE " + TABLE_USERS +
                    " ADD COLUMN password_iterations INTEGER NOT NULL " +
                    "DEFAULT 600000 CHECK(password_iterations > 0)");

            // Create transaction history table and index
            createTransactionTable(db);
            createTransactionIndex(db);

            migrateExistingPasswords(db);

        } else {
            throw new IllegalStateException(
                    "Unsupported database migration: " +
                            oldVersion + " to " + newVersion);
        }
    }

    // Migrate current plaintext passwords to salted PBKDF2 hashes
    private void migrateExistingPasswords(SQLiteDatabase db) {

        try {
            while (true) {
                long userId;
                String password;
                // Get one account that has not been migrated
                try (Cursor cursor = db.query(
                        TABLE_USERS,
                        new String[]{"id", "password"},
                        "password_salt = ?",
                        new String[]{""},
                        null,
                        null,
                        "id ASC",
                        "1")) {

                    // Finish migration when there are no unmigrated accounts left
                    if (!cursor.moveToFirst()) {
                        break;
                    }

                    userId = cursor.getLong(
                            cursor.getColumnIndexOrThrow("id"));

                    password = cursor.getString(
                            cursor.getColumnIndexOrThrow("password"));
                }

                // Generate secure password information
                String salt = PasswordHasher.generateSalt();
                int iterations = PasswordHasher.ITERATIONS;

                String passwordHash = PasswordHasher.hashPassword(
                        password,
                        salt,
                        iterations
                );

                // Replace plaintext with secure password information
                ContentValues values = new ContentValues();
                values.put("password", passwordHash);
                values.put("password_salt", salt);
                values.put("password_iterations", iterations);

                // Update existing user account
                int rowsAffected = db.update(
                        TABLE_USERS,
                        values,
                        "id = ?",
                        new String[]{String.valueOf(userId)}
                );

                if (rowsAffected != 1) {
                    throw new SQLException(
                            "Password migration failed for user ID: " + userId);
                }
            }

        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(
                    "Password migration failed", e);
        }
    }

    // Create a new user account with securely hashed password
    public boolean createUser(String username, String password) {

        // Validate registration information
        if (username == null || username.trim().isEmpty() ||
                password == null || password.isEmpty()) {
            return false;
        }

        try {
            // Generate unique random salt for the user
            String salt = PasswordHasher.generateSalt();

            // Get the password hashing iteration count
            int iterations = PasswordHasher.ITERATIONS;

            // Hash password using PBKDF2
            String passwordHash = PasswordHasher.hashPassword(
                    password,
                    salt,
                    iterations
            );

            SQLiteDatabase db = getWritableDatabase();

            // Store username and secure password information
            ContentValues values = new ContentValues();
            values.put("username", username);
            values.put("password", passwordHash);
            values.put("password_salt", salt);
            values.put("password_iterations", iterations);

            // Insert new user into the database
            long result = db.insert(TABLE_USERS, null, values);
            return result != -1;

        } catch (GeneralSecurityException | SQLException e) {
            return false;
        }
    }

// Check if username and password match
    public boolean checkLogin(String username, String password) {

        // Validate login information
        if (username == null || username.trim().isEmpty() ||
                password == null || password.isEmpty()) {
            return false;
        }

        try {
            SQLiteDatabase db = getReadableDatabase();
            String storedHash;
            String salt;
            int iterations;

            // Get stored password information for specified username
            try (Cursor cursor = db.query(
                    TABLE_USERS,
                    new String[]{"password", "password_salt",
                            "password_iterations"},
                    "username = ?",
                    new String[]{username},
                    null,
                    null,
                    null)) {

                // Reject login if username doesn't exist
                if (!cursor.moveToFirst()) {
                    return false;
                }

                storedHash = cursor.getString(cursor.getColumnIndexOrThrow("password"));
                salt = cursor.getString(cursor.getColumnIndexOrThrow("password_salt"));
                iterations = cursor.getInt(cursor.getColumnIndexOrThrow("password_iterations"));
            }

            // Reject invalid stored password information
            if (storedHash == null || storedHash.isEmpty() ||
                    salt == null || salt.isEmpty() || iterations <= 0) {
                return false;
            }

            // Verify entered password against the stored hash
            return PasswordHasher.verifyPassword(
                    password,
                    salt,
                    iterations,
                    storedHash
            );

        } catch (SQLException e) {
            return false;
        }
    }

    public int getUserId(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.rawQuery(
                "SELECT id FROM " + TABLE_USERS + " WHERE username = ?",
                new String[]{username})) {
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
        }
        return -1;
    }

    // ADD new inventory item and record addition as an atomic transaction
    public boolean addItem(int userId, String itemName, int quantity) {
        // Confirm inventory information before starting the transaction
        if (!isAuthorizedWarehouse(userId) || itemName == null || itemName.trim().isEmpty() || quantity < 0) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        // Start atomic database transaction
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put("user_id", userId);
            values.put("item_name", itemName);
            values.put("quantity", quantity);

            // Insert inventory item and retrieve its generated ID
            long itemId = db.insertOrThrow(TABLE_INVENTORY, null, values);

            // Record the inventory addition in transaction history
            insertTransaction(
                    db,
                    userId,
                    Math.toIntExact(itemId),
                    itemName,
                    0,
                    quantity,
                    "ADD"
            );

            // Commit both operations if successful
            db.setTransactionSuccessful();
            return true;

        } catch (SQLException | ArithmeticException e) {
            return false;
        } finally {
            db.endTransaction();
        }
    }

    // Get all inventory items for the authenticated warehouse
    public Cursor getAllItems(int userId) {
        SQLiteDatabase db = getReadableDatabase();

        // Return empty cursor if warehouse access is unauthorized
        if (!isAuthorizedWarehouse(userId)) {
            return db.rawQuery(
                    "SELECT * FROM " + TABLE_INVENTORY + " WHERE 1 = 0",
                    null
            );
        }

        return db.rawQuery(
                "SELECT * FROM " + TABLE_INVENTORY +
                        " WHERE user_id = ? ORDER BY id ASC",
                new String[]{String.valueOf(userId)}
        );
    }

    // UPDATE inventory quantity and record the change as an atomic transaction
    public boolean updateItemQuantity(int itemId, int userId, int quantity) {
        // Confirm input before starting the transaction
        if (itemId <= 0 || !isAuthorizedWarehouse(userId) || quantity < 0) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        // Start atomic database transaction
        db.beginTransaction();
        try {
            String itemName;
            int previousQuantity;

            // Get item's name and current quantity
            // Verify the item belongs to the specified warehouse
            try (Cursor cursor = db.query(
                    TABLE_INVENTORY,
                    new String[]{"item_name", "quantity"},
                    "id = ? AND user_id = ?",
                    new String[]{String.valueOf(itemId), String.valueOf(userId)},
                    null,
                    null,
                    null)) {

                if (!cursor.moveToFirst()) {
                    return false;
                }
                itemName = cursor.getString(
                        cursor.getColumnIndexOrThrow("item_name"));
                previousQuantity = cursor.getInt(
                        cursor.getColumnIndexOrThrow("quantity"));
            }

            // Don't create a history record if the quantity hasn't changed
            if (previousQuantity == quantity) {
                db.setTransactionSuccessful();
                return true;
            }

            // Update the inventory quantity
            ContentValues values = new ContentValues();
            values.put("quantity", quantity);

            int rowsAffected = db.update(
                    TABLE_INVENTORY,
                    values,
                    "id = ? AND user_id = ?",
                    new String[]{String.valueOf(itemId), String.valueOf(userId)}
            );

            // Confirm that only one inventory record was updated
            if (rowsAffected != 1) {
                return false;
            }

            // Record quantity change in transaction history
            insertTransaction(
                    db,
                    userId,
                    itemId,
                    itemName,
                    previousQuantity,
                    quantity,
                    "UPDATE"
            );

            // Commit both operations if successful
            db.setTransactionSuccessful();
            return true;

        } catch (SQLException e) {
            return false;
        } finally {
            db.endTransaction();
        }
    }

    // DELETE inventory item and record deletion as an atomic transaction
    public boolean deleteItem(int itemId, int userId) {
        // Confirm input before starting the transaction
        if (itemId <= 0 || !isAuthorizedWarehouse(userId)) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        // Begin atomic database transaction
        db.beginTransaction();
        try {
            String itemName;
            int previousQuantity;

            // Get item's information before deleting it
            // Make sure the item belongs to the specified warehouse
            try (Cursor cursor = db.query(
                    TABLE_INVENTORY,
                    new String[]{"item_name", "quantity"},
                    "id = ? AND user_id = ?",
                    new String[]{String.valueOf(itemId), String.valueOf(userId)},
                    null,
                    null,
                    null)) {

                if (!cursor.moveToFirst()) {
                    return false;
                }
                itemName = cursor.getString(
                        cursor.getColumnIndexOrThrow("item_name"));
                previousQuantity = cursor.getInt(
                        cursor.getColumnIndexOrThrow("quantity"));
            }

            // Delete the inventory item
            int rowsAffected = db.delete(
                    TABLE_INVENTORY,
                    "id = ? AND user_id = ?",
                    new String[]{String.valueOf(itemId), String.valueOf(userId)}
            );

            // Confirm that only one inventory record was deleted
            if (rowsAffected != 1) {
                return false;
            }

            // Record the deletion in transaction history
            insertTransaction(
                    db,
                    userId,
                    itemId,
                    itemName,
                    previousQuantity,
                    0,
                    "DELETE"
            );

            // Commit both operations if successful
            db.setTransactionSuccessful();
            return true;

        } catch (SQLException e) {
            return false;
        } finally {
            db.endTransaction();
        }
    }

    // Insert historical inventory transaction into database
    private void insertTransaction(SQLiteDatabase db, int warehouseId,
                                   int itemId, String itemName,
                                   int previousQuantity, int updatedQuantity,
                                   String operationType) {

        ContentValues values = new ContentValues();

        values.put("warehouse_id", warehouseId);
        values.put("item_id", itemId);
        values.put("item_name", itemName);
        values.put("previous_quantity", previousQuantity);
        values.put("updated_quantity", updatedQuantity);
        values.put("operation_type", operationType);
        values.put("timestamp", System.currentTimeMillis());

        // Throw exception if transaction record can't be inserted
        db.insertOrThrow(TABLE_TRANSACTIONS, null, values);
    }

    // Get transaction history for a specific warehouse
    public ArrayList<InventoryTransaction> getTransactionHistory(int warehouseId) {
        ArrayList<InventoryTransaction> transactions = new ArrayList<>();

        // Reject unauthorized warehouse access
        if (!isAuthorizedWarehouse(warehouseId)) {
            return transactions;
        }

        SQLiteDatabase db = this.getReadableDatabase();

        // Get only the specified warehouse's transactions ordered from newest to oldest
        try (Cursor cursor = db.query(
                TABLE_TRANSACTIONS,
                null,
                "warehouse_id = ?",
                new String[]{String.valueOf(warehouseId)},
                null,
                null,
                "timestamp DESC, transaction_id DESC")) {

            // Convert each row into an InventoryTransaction object
            while (cursor.moveToNext()) {
                InventoryTransaction transaction = new InventoryTransaction(
                        cursor.getInt(cursor.getColumnIndexOrThrow("transaction_id")),
                        cursor.getInt(cursor.getColumnIndexOrThrow("warehouse_id")),
                        cursor.getInt(cursor.getColumnIndexOrThrow("item_id")),
                        cursor.getString(cursor.getColumnIndexOrThrow("item_name")),
                        cursor.getInt(cursor.getColumnIndexOrThrow("previous_quantity")),
                        cursor.getInt(cursor.getColumnIndexOrThrow("updated_quantity")),
                        cursor.getString(cursor.getColumnIndexOrThrow("operation_type")),
                        cursor.getLong(cursor.getColumnIndexOrThrow("timestamp"))
                );
                transactions.add(transaction);
            }
        }
        return transactions;
    }
}