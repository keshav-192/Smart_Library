package com.example.myapplication.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.example.myapplication.R;
import com.example.myapplication.databinding.ItemTransactionBinding;
import com.example.myapplication.models.Transaction;
import com.google.firebase.firestore.FirebaseFirestore;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder> {
    private List<Transaction> transactionList = new ArrayList<>();
    private List<Transaction> fullList = new ArrayList<>();
    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
    private FirebaseFirestore db = FirebaseFirestore.getInstance();
    private OnTransactionClickListener listener;

    public interface OnTransactionClickListener {
        void onReturnClick(Transaction transaction);
    }

    public void setTransactionList(List<Transaction> transactionList) {
        this.fullList = new ArrayList<>(transactionList);
        this.transactionList = transactionList;
        notifyDataSetChanged();
    }

    public void filter(String query) {
        List<Transaction> filteredList = new ArrayList<>();
        if (query == null || query.isEmpty()) {
            filteredList.addAll(fullList);
        } else {
            String filterPattern = query.toLowerCase().trim();
            for (Transaction item : fullList) {
                if (item.getUserId().toLowerCase().contains(filterPattern) || 
                    item.getBookId().toLowerCase().contains(filterPattern)) {
                    filteredList.add(item);
                }
            }
        }
        this.transactionList = filteredList;
        notifyDataSetChanged();
    }

    public void setOnTransactionClickListener(OnTransactionClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public TransactionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTransactionBinding binding = ItemTransactionBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new TransactionViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull TransactionViewHolder holder, int position) {
        Transaction trans = transactionList.get(position);
        
        db.collection("books").document(trans.getBookId()).get()
            .addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    holder.binding.tvTransBookTitle.setText(documentSnapshot.getString("title"));
                }
            });

        holder.binding.tvIssueDate.setText("Issued: " + dateFormat.format(trans.getIssueDate()));
        holder.binding.tvReturnDate.setText("Due: " + dateFormat.format(trans.getReturnDate()));
        holder.binding.tvTransStatus.setText(trans.getStatus());

        if (trans.getStatus().equals("Returned")) {
            holder.binding.tvActualReturnDate.setVisibility(View.VISIBLE);
            if (trans.getActualReturnDate() != null) {
                holder.binding.tvActualReturnDate.setText("Returned: " + dateFormat.format(trans.getActualReturnDate()));
            }
            holder.binding.tvTransStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.black));
            
            if (trans.getFine() > 0) {
                holder.binding.fineLayout.setVisibility(View.VISIBLE);
                holder.binding.tvFine.setText("Fine: ₹" + (int)trans.getFine());
                holder.binding.tvFine.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.red));
                
                // Calculate late days for display
                if (trans.getActualReturnDate() != null && trans.getReturnDate() != null) {
                    long diff = trans.getActualReturnDate().getTime() - trans.getReturnDate().getTime();
                    if (diff > 0) {
                        long daysLate = TimeUnit.MILLISECONDS.toDays(diff);
                        holder.binding.tvLateDays.setVisibility(View.VISIBLE);
                        holder.binding.tvLateDays.setText("(" + daysLate + " Days Late)");
                    } else {
                        holder.binding.tvLateDays.setVisibility(View.GONE);
                    }
                }
            } else {
                holder.binding.fineLayout.setVisibility(View.VISIBLE);
                holder.binding.tvFine.setText("Fine: ₹0");
                holder.binding.tvFine.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.black));
                holder.binding.tvLateDays.setVisibility(View.GONE);
            }
        } else {
            // Borrowed status
            holder.binding.tvActualReturnDate.setVisibility(View.GONE);
            
            long diffInMillis = new Date().getTime() - trans.getReturnDate().getTime();
            if (diffInMillis > 0) {
                // Overdue
                long daysLate = TimeUnit.MILLISECONDS.toDays(diffInMillis);
                double estimatedFine = daysLate * 5; // Using 5 as per existing logic
                holder.binding.fineLayout.setVisibility(View.VISIBLE);
                holder.binding.tvFine.setText("Pending Fine: ₹" + (int)estimatedFine);
                holder.binding.tvFine.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.red));
                holder.binding.tvLateDays.setVisibility(View.VISIBLE);
                holder.binding.tvLateDays.setText("(" + daysLate + " Days Overdue)");
                holder.binding.tvTransStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.red));
            } else {
                // Not overdue yet
                holder.binding.fineLayout.setVisibility(View.VISIBLE);
                holder.binding.tvFine.setText("No Fine");
                holder.binding.tvFine.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.black));
                holder.binding.tvLateDays.setVisibility(View.GONE);
                holder.binding.tvTransStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.black));
            }
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null && trans.getStatus().equals("Borrowed")) {
                listener.onReturnClick(trans);
            }
        });
    }

    @Override
    public int getItemCount() {
        return transactionList.size();
    }

    static class TransactionViewHolder extends RecyclerView.ViewHolder {
        ItemTransactionBinding binding;
        public TransactionViewHolder(ItemTransactionBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
