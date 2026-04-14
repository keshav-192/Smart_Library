package com.example.myapplication.fragments.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.myapplication.R;
import com.example.myapplication.adapters.TransactionAdapter;
import com.example.myapplication.databinding.FragmentReturnBookBinding;
import com.example.myapplication.models.Transaction;
import com.example.myapplication.models.User;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.WriteBatch;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class ReturnBookFragment extends Fragment {
    private FragmentReturnBookBinding binding;
    private FirebaseFirestore db;
    private List<User> userList = new ArrayList<>();
    private TransactionAdapter adapter;
    private String currentSelectedUserId = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentReturnBookBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = FirebaseFirestore.getInstance();
        
        adapter = new TransactionAdapter();
        binding.rvIssuedBooks.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvIssuedBooks.setAdapter(adapter);

        loadUsers();

        binding.actvUserReturn.setOnItemClickListener((parent, v, position, id) -> {
            String selected = (String) parent.getItemAtPosition(position);
            for (User user : userList) {
                String display = user.getLibraryId() + " - " + user.getName();
                if (display.equals(selected)) {
                    currentSelectedUserId = user.getId();
                    loadUserIssuedBooks(currentSelectedUserId);
                    break;
                }
            }
        });

        adapter.setOnTransactionClickListener(this::showReturnConfirmation);
    }

    private void loadUsers() {
        db.collection("users").whereEqualTo("role", "student").get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                if (binding == null) return;
                userList.clear();
                List<String> userNames = new ArrayList<>();
                for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                    User u = doc.toObject(User.class);
                    u.setId(doc.getId());
                    userList.add(u);
                    userNames.add(u.getLibraryId() + " - " + u.getName());
                }
                if (getContext() != null) {
                    ArrayAdapter<String> arrayAdapter = new ArrayAdapter<>(getContext(), R.layout.item_dropdown, userNames);
                    binding.actvUserReturn.setAdapter(arrayAdapter);
                }
            });
    }

    private void loadUserIssuedBooks(String userId) {
        binding.progressBar.setVisibility(View.VISIBLE);
        db.collection("transactions")
            .whereEqualTo("userId", userId)
            .whereEqualTo("status", "Borrowed")
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                if (binding == null) return;
                binding.progressBar.setVisibility(View.GONE);
                List<Transaction> transactions = new ArrayList<>();
                for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                    Transaction t = doc.toObject(Transaction.class);
                    t.setId(doc.getId());
                    transactions.add(t);
                }
                adapter.setTransactionList(transactions);

                if (transactions.isEmpty()) {
                    Toast.makeText(getContext(), "No active borrowed books for this user", Toast.LENGTH_SHORT).show();
                }
            }).addOnFailureListener(e -> {
                if (binding != null) binding.progressBar.setVisibility(View.GONE);
            });
    }

    private void showReturnConfirmation(Transaction transaction) {
        // Calculate potential fine for display in the dialog
        long fine = 0;
        Date now = new Date();
        if (transaction.getReturnDate() != null && now.after(transaction.getReturnDate())) {
            long diffInMillis = now.getTime() - transaction.getReturnDate().getTime();
            long daysLate = TimeUnit.MILLISECONDS.toDays(diffInMillis);
            fine = daysLate * 5;
        }

        String message = fine > 0 ?
            "Confirm return? Overdue fine: ₹" + fine :
            "Confirm book return?";

        new AlertDialog.Builder(requireContext())
            .setTitle("Return Book")
            .setMessage(message)
            .setPositiveButton("Confirm Return", (dialog, which) -> performReturnTransaction(transaction))
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void performReturnTransaction(Transaction transaction) {
        if (binding == null) return;
        binding.progressBar.setVisibility(View.VISIBLE);

        Date returnDate = new Date();
        long calculatedFine = 0;
        if (transaction.getReturnDate() != null && returnDate.after(transaction.getReturnDate())) {
            long diffInMillis = returnDate.getTime() - transaction.getReturnDate().getTime();
            long daysLate = TimeUnit.MILLISECONDS.toDays(diffInMillis);
            calculatedFine = daysLate * 5;
        }
        final long fine = calculatedFine;

        // Use WriteBatch for atomic updates
        WriteBatch batch = db.batch();

        DocumentReference transRef = db.collection("transactions").document(transaction.getId());
        batch.update(transRef,
            "status", "Returned",
            "actualReturnDate", returnDate,
            "fine", (double) fine
        );

        DocumentReference bookRef = db.collection("books").document(transaction.getBookId());
        batch.update(bookRef, "issuedCopies", FieldValue.increment(-1));

        batch.commit().addOnSuccessListener(aVoid -> {
            if (binding == null) return;
            binding.progressBar.setVisibility(View.GONE);
            Toast.makeText(getContext(), "Book returned successfully" + (fine > 0 ? ". Fine: ₹" + fine : ""), Toast.LENGTH_LONG).show();
            if (currentSelectedUserId != null) {
                loadUserIssuedBooks(currentSelectedUserId);
            }
        }).addOnFailureListener(e -> {
            if (binding == null) return;
            binding.progressBar.setVisibility(View.GONE);
            Toast.makeText(getContext(), "Failed to return book: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
