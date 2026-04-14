package com.example.myapplication.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.example.myapplication.databinding.FragmentHomeBinding;
import com.example.myapplication.models.Book;
import com.example.myapplication.models.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class HomeFragment extends Fragment {
    private FragmentHomeBinding binding;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private List<ListenerRegistration> listeners = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        startRealTimeUpdates();
    }

    private void startRealTimeUpdates() {
        if (binding == null) return;
        binding.progressBarHome.setVisibility(View.VISIBLE);

        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            // User Profile Listener
            listeners.add(db.collection("users").document(currentUser.getUid())
                .addSnapshotListener((doc, e) -> {
                    if (binding != null && doc != null && doc.exists()) {
                        User user = doc.toObject(User.class);
                        if (user != null && user.getName() != null) {
                            binding.tvUserName.setText(user.getName());
                        }
                    }
                    if (binding != null) binding.progressBarHome.setVisibility(View.GONE);
                }));

            // Issued Books and Overdue count listener
            listeners.add(db.collection("transactions")
                .whereEqualTo("userId", currentUser.getUid())
                .whereEqualTo("status", "Borrowed")
                .addSnapshotListener((snapshots, e) -> {
                    if (binding != null && snapshots != null) {
                        int totalIssued = snapshots.size();
                        int overdueCount = 0;
                        Date now = new Date();
                        
                        for (QueryDocumentSnapshot doc : snapshots) {
                            Date dueDate = doc.getDate("returnDate");
                            if (dueDate != null && now.after(dueDate)) {
                                overdueCount++;
                            }
                        }
                        
                        binding.tvIssuedBooks.setText(String.valueOf(totalIssued));
                        // Updated ID to match XML
                        binding.tvOverdueBooksHome.setText(String.valueOf(overdueCount));
                    }
                }));
        }

        // Physical Books Listener (Stats)
        listeners.add(db.collection("books")
            .addSnapshotListener((snapshots, e) -> {
                if (binding != null && snapshots != null) {
                    int totalCopies = 0;
                    int uniqueBooks = snapshots.size();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        Book b = doc.toObject(Book.class);
                        totalCopies += b.getTotalCopies();
                    }
                    binding.tvTotalBooks.setText(String.valueOf(totalCopies));
                    binding.tvUniqueBooks.setText(String.valueOf(uniqueBooks));
                }
            }));

        // Total Ebooks Listener
        listeners.add(db.collection("ebooks")
            .addSnapshotListener((snapshots, e) -> {
                if (binding != null && snapshots != null) {
                    binding.tvEBooks.setText(String.valueOf(snapshots.size()));
                }
            }));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        for (ListenerRegistration lr : listeners) lr.remove();
        binding = null;
    }
}
