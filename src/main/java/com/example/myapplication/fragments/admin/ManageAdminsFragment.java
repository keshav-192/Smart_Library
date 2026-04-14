package com.example.myapplication.fragments.admin;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.myapplication.adapters.UserAdapter;
import com.example.myapplication.databinding.FragmentManageAdminsBinding;
import com.example.myapplication.models.User;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.List;

public class ManageAdminsFragment extends Fragment {
    private FragmentManageAdminsBinding binding;
    private FirebaseFirestore db;
    private UserAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentManageAdminsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = FirebaseFirestore.getInstance();

        setupRecyclerView();
        loadAdminsFromCollection();
    }

    private void setupRecyclerView() {
        adapter = new UserAdapter();
        binding.rvAdmins.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvAdmins.setAdapter(adapter);
    }

    private void loadAdminsFromCollection() {
        binding.progressBar.setVisibility(View.VISIBLE);
        // Ab hum seedha 'admins' collection se read kar rahe hain
        db.collection("admins")
            .addSnapshotListener((value, error) -> {
                if (binding == null) return;
                binding.progressBar.setVisibility(View.GONE);
                
                if (error != null) {
                    Log.e("ManageAdmins", "Error loading admins", error);
                    return;
                }

                List<User> adminList = new ArrayList<>();
                if (value != null) {
                    for (QueryDocumentSnapshot doc : value) {
                        // Data ko User model mein map kar rahe hain display ke liye
                        User admin = new User();
                        admin.setName(doc.getString("name"));
                        admin.setLibraryId(doc.getString("username")); // Admin ke liye username hi ID hai
                        admin.setRole("admin");
                        admin.setBranch("Library Management");
                        admin.setCollege("Main Branch");
                        adminList.add(admin);
                    }
                }
                adapter.setUserList(adminList);
                
                if (adminList.isEmpty()) {
                    Log.d("ManageAdmins", "No admins found in 'admins' collection");
                }
            });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
