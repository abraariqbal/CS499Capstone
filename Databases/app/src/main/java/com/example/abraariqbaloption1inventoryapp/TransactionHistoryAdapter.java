package com.example.abraariqbaloption1inventoryapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

// Adapter responsible for displaying inventory transaction records
public class TransactionHistoryAdapter extends
        RecyclerView.Adapter<TransactionHistoryAdapter.TransactionViewHolder> {

    private final ArrayList<InventoryTransaction> transactions;
    // Date and time for transaction timestamps
    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("MMM d, yyyy - h:mm a",
                    Locale.getDefault());

    public TransactionHistoryAdapter(
            ArrayList<InventoryTransaction> transactions) {
        this.transactions = transactions;
    }

    // Create layout for an individual transaction record
    @NonNull
    @Override
    public TransactionViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_transaction, parent, false);
        return new TransactionViewHolder(view);
    }

    // Populate the layout with transaction data
    @Override
    public void onBindViewHolder(
            @NonNull TransactionViewHolder holder, int position) {
        InventoryTransaction transaction = transactions.get(position);

        // Show item name
        holder.itemName.setText(transaction.getItemName());

        // Show operation type
        holder.operation.setText(
                "Operation: " + transaction.getOperationType());

        // Display previous and updated quantities
        holder.quantity.setText(
                "Quantity: " + transaction.getPreviousQuantity()
                        + " → " + transaction.getUpdatedQuantity());

        // Convert timestamp into a readable date and time
        String formattedTimestamp = dateFormat.format(new Date(transaction.getTimestamp()));
        holder.timestamp.setText(formattedTimestamp);
    }

    @Override
    public int getItemCount() {
        return transactions.size();
    }

    // ViewHolder for each transaction record
    public static class TransactionViewHolder
            extends RecyclerView.ViewHolder {
        private final TextView itemName;
        private final TextView operation;
        private final TextView quantity;
        private final TextView timestamp;

        public TransactionViewHolder(@NonNull View itemView) {
            super(itemView);
            itemName = itemView.findViewById(R.id.transactionItemName);
            operation = itemView.findViewById(R.id.transactionOperation);
            quantity = itemView.findViewById(R.id.transactionQuantity);
            timestamp = itemView.findViewById(R.id.transactionTimestamp);
        }
    }
}
