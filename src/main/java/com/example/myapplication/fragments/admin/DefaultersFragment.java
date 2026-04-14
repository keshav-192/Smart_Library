package com.example.myapplication.fragments.admin;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.myapplication.adapters.TransactionAdapter;
import com.example.myapplication.databinding.FragmentDefaultersBinding;
import com.example.myapplication.models.Transaction;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class DefaultersFragment extends Fragment {
    private FragmentDefaultersBinding binding;
    private FirebaseFirestore db;
    private TransactionAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentDefaultersBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = FirebaseFirestore.getInstance();
        
        adapter = new TransactionAdapter();
        binding.rvDefaulters.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvDefaulters.setAdapter(adapter);

        setupSearch();
        loadDefaulters();
    }

    private void setupSearch() {
        binding.etSearchDefaulters.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void loadDefaulters() {
        binding.progressBar.setVisibility(View.VISIBLE);
        Date now = new Date();
        
        db.collection("transactions")
            .whereEqualTo("status", "Borrowed")
            .whereLessThan("returnDate", now)
            .addSnapshotListener((value, error) -> {
                if (binding == null) return;
                binding.progressBar.setVisibility(View.GONE);
                if (value != null) {
                    List<Transaction> defaulters = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : value) {
                        defaulters.add(doc.toObject(Transaction.class));
                    }
                    adapter.setTransactionList(defaulters);
                    // Re-apply filter if there's text in search bar
                    adapter.filter(binding.etSearchDefaulters.getText().toString());
                }
            });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
