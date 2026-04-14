package com.example.myapplication.fragments.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.myapplication.adapters.TransactionAdapter;
import com.example.myapplication.databinding.FragmentUserDetailsBinding;
import com.example.myapplication.models.Transaction;
import com.example.myapplication.models.User;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class UserDetailsFragment extends Fragment {
    private FragmentUserDetailsBinding binding;
    private FirebaseFirestore db;
    private String userId;
    private TransactionAdapter activeAdapter;
    private TransactionAdapter historyAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentUserDetailsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = FirebaseFirestore.getInstance();

        activeAdapter = new TransactionAdapter();
        historyAdapter = new TransactionAdapter();

        binding.rvActiveTransactions.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvActiveTransactions.setAdapter(activeAdapter);

        binding.rvTransactionHistory.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvTransactionHistory.setAdapter(historyAdapter);

        if (getArguments() != null) {
            userId = getArguments().getString("userId");
            loadUserData();
            loadUserTransactions();
        }
    }

    private void loadUserData() {
        db.collection("users").document(userId).get().addOnSuccessListener(documentSnapshot -> {
            if (binding != null && documentSnapshot.exists()) {
                User user = documentSnapshot.toObject(User.class);
                if (user != null) {
                    binding.tvDetailName.setText(user.getName());
                    binding.tvDetailLibraryId.setText("Library ID: " + user.getLibraryId());
                    binding.tvDetailContact.setText("Email: " + user.getEmail() + "\nPhone: " + user.getPhone());
                }
            }
        });
    }

    private void loadUserTransactions() {
        binding.progressBar.setVisibility(View.VISIBLE);
        // Using a simple query and filtering in memory to avoid index requirements
        db.collection("transactions")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (binding == null) return;
                    binding.progressBar.setVisibility(View.GONE);
                    
                    List<Transaction> activeList = new ArrayList<>();
                    List<Transaction> historyList = new ArrayList<>();

                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        Transaction trans = doc.toObject(Transaction.class);
                        if ("Borrowed".equalsIgnoreCase(trans.getStatus())) {
                            activeList.add(trans);
                        } else if ("Returned".equalsIgnoreCase(trans.getStatus())) {
                            historyList.add(trans);
                        }
                    }
                    
                    // Sort in memory by date descending
                    Collections.sort(activeList, (t1, t2) -> t2.getIssueDate().compareTo(t1.getIssueDate()));
                    Collections.sort(historyList, (t1, t2) -> {
                        if (t1.getActualReturnDate() != null && t2.getActualReturnDate() != null) {
                            return t2.getActualReturnDate().compareTo(t1.getActualReturnDate());
                        }
                        return t2.getIssueDate().compareTo(t1.getIssueDate());
                    });
                    
                    activeAdapter.setTransactionList(activeList);
                    historyAdapter.setTransactionList(historyList);
                    
                    binding.tvNoActive.setVisibility(activeList.isEmpty() ? View.VISIBLE : View.GONE);
                    binding.tvNoHistory.setVisibility(historyList.isEmpty() ? View.VISIBLE : View.GONE);

                }).addOnFailureListener(e -> {
                    if (binding != null) binding.progressBar.setVisibility(View.GONE);
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
