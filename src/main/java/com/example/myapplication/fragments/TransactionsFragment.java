package com.example.myapplication.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.myapplication.adapters.TransactionAdapter;
import com.example.myapplication.databinding.FragmentTransactionsBinding;
import com.example.myapplication.models.Transaction;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.List;

public class TransactionsFragment extends Fragment {
    private FragmentTransactionsBinding binding;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private TransactionAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentTransactionsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        
        adapter = new TransactionAdapter();
        binding.rvTransactions.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvTransactions.setAdapter(adapter);

        loadTransactions("Borrowed");

        binding.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                if (tab.getText() != null) {
                    loadTransactions(tab.getText().toString());
                }
            }
            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}
            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void loadTransactions(String status) {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null || binding == null) return;

        String userId = currentUser.getUid();
        binding.progressBar.setVisibility(View.VISIBLE);
        
        db.collection("transactions")
            .whereEqualTo("userId", userId)
            .whereEqualTo("status", status)
            .addSnapshotListener((value, error) -> {
                if (binding != null) {
                    binding.progressBar.setVisibility(View.GONE);
                    if (value != null) {
                        List<Transaction> transactions = new ArrayList<>();
                        for (QueryDocumentSnapshot doc : value) {
                            transactions.add(doc.toObject(Transaction.class));
                        }
                        adapter.setTransactionList(transactions);
                    }
                }
            });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
