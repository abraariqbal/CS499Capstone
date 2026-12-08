package com.example.abraariqbaloption1inventoryapp;
import android.os.Bundle;
import android.content.Intent;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;

// Responsible for displaying warehouse transaction history
    public class TransactionHistoryActivity extends AppCompatActivity {
        private DatabaseHelper dbHelper;
        private SessionManager sessionManager;
        private RecyclerView transactionRecyclerView;
        private TextView emptyHistoryMessage;

        @Override
        protected void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            setContentView(R.layout.activity_transaction_history);

            sessionManager = new SessionManager(this);

            // Get the authenticated warehouse ID
            int userId = sessionManager.getUserId();

            if (userId <= 0) {
                Intent intent = new Intent(this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
                return;
            }

            dbHelper = new DatabaseHelper(this);

            // Initialize UI components
            transactionRecyclerView =
                    findViewById(R.id.transactionRecyclerView);

            emptyHistoryMessage =
                    findViewById(R.id.emptyHistoryMessage);

            Button backToInventoryButton =
                    findViewById(R.id.backToInventoryButton);

            transactionRecyclerView.setLayoutManager(
                    new LinearLayoutManager(this));

            // Return to the existing inventory screen
            backToInventoryButton.setOnClickListener(v -> finish());
        }

    // Validate session and refresh history when the activity resumes
    @Override
    protected void onResume() {
        super.onResume();

        if (isFinishing() || dbHelper == null) {
            return;
        }

        // Get currently authenticated warehouse ID
        int userId = sessionManager.getUserId();

        if (userId <= 0) {
            Intent intent = new Intent(this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                    Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }

        // Refresh transaction history for authenticated warehouse
        loadTransactionHistory(userId);
    }

        // Get and display warehouse-specific transaction history
        private void loadTransactionHistory(int userId) {

            ArrayList<InventoryTransaction> transactions =
                    dbHelper.getTransactionHistory(userId);

            // Display message if no transactions exist
            if (transactions.isEmpty()) {
                emptyHistoryMessage.setVisibility(View.VISIBLE);
                transactionRecyclerView.setVisibility(View.GONE);
            } else {
                emptyHistoryMessage.setVisibility(View.GONE);
                transactionRecyclerView.setVisibility(View.VISIBLE);
            }

            // Connect transaction records to the RecyclerView
            TransactionHistoryAdapter adapter =
                    new TransactionHistoryAdapter(transactions);

            transactionRecyclerView.setAdapter(adapter);
        }

        @Override
        protected void onDestroy() {
            if (dbHelper != null) {
                dbHelper.close();
            }
            super.onDestroy();
        }
    }

