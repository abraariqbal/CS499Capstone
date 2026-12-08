package com.example.abraariqbaloption1inventoryapp;

import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageButton;
import android.content.Intent;
import android.widget.TextView;
import android.database.Cursor;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import java.util.ArrayList;
import java.util.List;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.view.View;
import android.widget.AdapterView;

public class InventoryActivity extends AppCompatActivity {
    private RecyclerView inventoryRecyclerView;
    private DatabaseHelper databaseHelper;
    private InventoryAdapter inventoryAdapter;
    private final List<InventoryItem> inventoryItems = new ArrayList<>();
    private final List<InventoryItem> displayedItems = new ArrayList<>();
    private String currentSearchQuery = "";
    private SessionManager sessionManager;
    private int userId;
    private InventoryDashboard inventoryDashboard;
    private TextView totalItemsText;
    private TextView totalQuantityText;
    private TextView lowStockText;
    private TextView outOfStockText;
    private EditText searchInput;
    private Button searchButton;
    private Spinner sortSpinner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_inventory);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        databaseHelper = new DatabaseHelper(this);

        // Get authenticated warehouse account ID
        sessionManager = new SessionManager(this);
        userId = sessionManager.getUserId();

        // Redirect to login screen if no warehouse session exists
        if (userId == -1) {
            Intent intent = new Intent(InventoryActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
            return;
        }

        // Initialize inventory dashboard
        inventoryDashboard = new InventoryDashboard();

        totalItemsText = findViewById(R.id.totalItemsText);
        totalQuantityText = findViewById(R.id.totalQuantityText);
        lowStockText = findViewById(R.id.lowStockText);
        outOfStockText = findViewById(R.id.outOfStockText);

        // Initialize search and sorting controls
        searchInput = findViewById(R.id.searchInput);
        searchButton = findViewById(R.id.searchButton);
        sortSpinner = findViewById(R.id.sortSpinner);

        inventoryRecyclerView = findViewById(R.id.inventoryRecyclerView);
        ExtendedFloatingActionButton addItemButton = findViewById(R.id.addItemButton);
        ImageButton settingsButton = findViewById(R.id.settingsButton);
        Button logoutButton = findViewById(R.id.logoutButton);
        Button transactionHistoryButton = findViewById(R.id.transactionHistoryButton);

        // Set up inventory sorting options
        String[] sortOptions = {
                "Default (Original Order)",
                "Name (A-Z)",
                "Restocking Priority",
                "Quantity (Low to High)",
                "Quantity (High to Low)"
        };

        ArrayAdapter<String> sortAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                sortOptions
        );

        sortAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        sortSpinner.setAdapter(sortAdapter);

        // Update inventory when a sorting option is selected
        sortSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateDisplayedItems();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        // Search inventory when Search button is pressed
        searchButton.setOnClickListener(v -> {
            currentSearchQuery = searchInput.getText().toString().trim();
            updateDisplayedItems();
        });

        // Display inventory records in vertical list
        inventoryRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        inventoryAdapter = new InventoryAdapter(displayedItems, databaseHelper, userId, this::loadInventory);
        inventoryRecyclerView.setAdapter(inventoryAdapter);

        // Open the Add Item screen
        addItemButton.setOnClickListener(v -> {
            Intent intent = new Intent(InventoryActivity.this, AddItemActivity.class);
            startActivity(intent);
        });

        // Open SMS notification settings screen
        settingsButton.setOnClickListener(v -> {
            Intent intent = new Intent(InventoryActivity.this, smsSettingActivity.class);
            startActivity(intent);
        });

        // Open inventory transaction history screen
        transactionHistoryButton.setOnClickListener(v -> {
            Intent intent = new Intent(InventoryActivity.this,
                    TransactionHistoryActivity.class);
            startActivity(intent);
        });

        // Clear warehouse session and return to login screen when logging out
        logoutButton.setOnClickListener(v -> {
            sessionManager.clearSession();
            Intent intent = new Intent(InventoryActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    // Refresh visible inventory based on current search
    private void updateDisplayedItems() {
        List<InventoryItem> results;

        if (currentSearchQuery.isEmpty()) {
            results = new ArrayList<>(inventoryItems);
        } else {
            results = InventoryAlgorithms.searchByName(
                    inventoryItems,
                    currentSearchQuery
            );
        }

        // Apply the selected sorting option
        int selectedSort = sortSpinner.getSelectedItemPosition();

        switch (selectedSort) {
            case 1:
                // Name (A-Z)
                results = InventoryAlgorithms.sortByName(results);
                break;

            case 2:
                // Restocking Priority
                results = InventoryAlgorithms.prioritizeRestocking(results, 5);
                break;

            case 3:
                // Quantity (Low to High)
                results = InventoryAlgorithms.sortByQuantityAscending(results);
                break;

            case 4:
                // Quantity (High to Low)
                results = InventoryAlgorithms.sortByQuantityDescending(results);
                break;

            case 0:
            default:
                // Default: keep original inventory order
                break;
        }

        // Update RecyclerView
        displayedItems.clear();
        displayedItems.addAll(results);
        inventoryAdapter.notifyDataSetChanged();
    }

    // Refresh inventory whenever this screen becomes visible
    @Override
    protected void onResume() {
        super.onResume();
        loadInventory();
    }
    private void loadInventory() {
        // Verify warehouse session before loading inventory
        userId = sessionManager.getUserId();
        if (userId == -1) {
            Intent intent = new Intent(InventoryActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
            return;
        }
        inventoryItems.clear();
        try (Cursor cursor = databaseHelper.getAllItems(userId)) {
            int idColumn = cursor.getColumnIndexOrThrow("id");
            int nameColumn = cursor.getColumnIndexOrThrow("item_name");
            int quantityColumn = cursor.getColumnIndexOrThrow("quantity");
            while (cursor.moveToNext()) {
                int id = cursor.getInt(idColumn);
                String name = cursor.getString(nameColumn);
                int quantity = cursor.getInt(quantityColumn);
                inventoryItems.add(new InventoryItem(id, name, quantity));
            }
        }

        // Refresh displayed inventory using current search and sorting options
        updateDisplayedItems();

        // Update dashboard using complete inventory
        updateDashboard();
    }

    // Update inventory dashboard stats
    private void updateDashboard() {
        inventoryDashboard.calculateStatistics(inventoryItems);
        totalItemsText.setText("Total Items\n" + inventoryDashboard.getTotalItems());
        totalQuantityText.setText("Total Quantity\n" + inventoryDashboard.getTotalQuantity());
        lowStockText.setText("Low Stock\n" + inventoryDashboard.getLowStockCount());
        outOfStockText.setText("Out of Stock\n" + inventoryDashboard.getOutOfStockCount());
    }
}