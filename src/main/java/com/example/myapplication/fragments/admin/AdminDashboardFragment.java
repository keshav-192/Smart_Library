package com.example.myapplication.fragments.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import com.example.myapplication.R;
import com.example.myapplication.databinding.FragmentAdminDashboardBinding;
import com.example.myapplication.models.Book;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class AdminDashboardFragment extends Fragment {
    private FragmentAdminDashboardBinding binding;
    private FirebaseFirestore db;
    private List<ListenerRegistration> listeners = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminDashboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = FirebaseFirestore.getInstance();

        startRealTimeUpdates();
        setupClickListeners();
    }

    private void setupClickListeners() {
        View.OnClickListener manageCatalogListener = v -> 
            Navigation.findNavController(v).navigate(R.id.action_nav_admin_dashboard_to_nav_catalog);

        binding.btnManageBooks.setOnClickListener(manageCatalogListener);
    }

    private void startRealTimeUpdates() {
        if (binding == null) return;

        // Total Users
        listeners.add(db.collection("users").whereEqualTo("role", "student")
            .addSnapshotListener((snapshots, e) -> {
                if (binding != null && snapshots != null) {
                    binding.tvTotalUsers.setText(String.valueOf(snapshots.size()));
                }
            }));

        // Physical Books Stats
        listeners.add(db.collection("books")
            .addSnapshotListener((snapshots, e) -> {
                if (binding != null && snapshots != null) {
                    int totalCopies = 0;
                    int uniqueBooks = snapshots.size();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        Book b = doc.toObject(Book.class);
                        totalCopies += b.getTotalCopies();
                    }
                    binding.tvAdminTotalBooks.setText(String.valueOf(totalCopies));
                    binding.tvUniqueBooksAdmin.setText(String.valueOf(uniqueBooks));
                }
            }));

        // E-Books Stats - ADDED THIS
        listeners.add(db.collection("ebooks")
            .addSnapshotListener((snapshots, e) -> {
                if (binding != null && snapshots != null) {
                    binding.tvAdminEBooks.setText(String.valueOf(snapshots.size()));
                }
            }));

        // Issued Books
        listeners.add(db.collection("transactions").whereEqualTo("status", "Borrowed")
            .addSnapshotListener((snapshots, e) -> {
                if (binding != null && snapshots != null) {
                    binding.tvAdminIssuedBooks.setText(String.valueOf(snapshots.size()));
                }
            }));

        // Overdue Books
        listeners.add(db.collection("transactions")
            .whereEqualTo("status", "Borrowed")
            .addSnapshotListener((snapshots, e) -> {
                if (binding != null && snapshots != null) {
                    int overdueCount = 0;
                    Date now = new Date();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        Date returnDate = doc.getDate("returnDate");
                        if (returnDate != null && now.after(returnDate)) {
                            overdueCount++;
                        }
                    }
                    binding.tvOverdueBooks.setText(String.valueOf(overdueCount));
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
