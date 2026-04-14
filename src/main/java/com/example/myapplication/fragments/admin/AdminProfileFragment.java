package com.example.myapplication.fragments.admin;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.example.myapplication.activities.LandingActivity;
import com.example.myapplication.databinding.FragmentAdminProfileBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

public class AdminProfileFragment extends Fragment {
    private FragmentAdminProfileBinding binding;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private boolean isEditMode = false;
    private String adminUsername = "Librarian";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        loadAdminData();
        loadSystemStats();

        binding.btnEditSave.setOnClickListener(v -> toggleEditMode());

        binding.btnLogout.setOnClickListener(v -> {
            mAuth.signOut();
            Intent intent = new Intent(getActivity(), LandingActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });
    }

    private void toggleEditMode() {
        if (isEditMode) {
            saveProfileData();
        } else {
            isEditMode = true;
            binding.etEmail.setEnabled(true);
            binding.etPhone.setEnabled(true);
            binding.etEmail.setFocusableInTouchMode(true);
            binding.etPhone.setFocusableInTouchMode(true);
            binding.btnEditSave.setText("Save Profile");
            binding.etEmail.requestFocus();
            Toast.makeText(getContext(), "Editing enabled", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean isValidMobile(String phone) {
        return phone != null && phone.length() == 10 && phone.matches("[6-9][0-9]{9}");
    }

    private void saveProfileData() {
        String email = binding.etEmail.getText().toString().trim();
        String phone = binding.etPhone.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            binding.etEmail.setError("Email required");
            return;
        }

        if (!isValidMobile(phone)) {
            binding.etPhone.setError("Invalid phone: Must be 10 digits starting with 6-9");
            return;
        }

        binding.btnEditSave.setEnabled(false);
        Map<String, Object> updates = new HashMap<>();
        updates.put("email", email);
        updates.put("phone", phone);

        db.collection("admins").document(adminUsername)
            .set(updates, SetOptions.merge())
            .addOnSuccessListener(aVoid -> {
                if (binding != null) {
                    isEditMode = false;
                    binding.btnEditSave.setEnabled(true);
                    updateUIForDisplayMode();
                    Toast.makeText(getContext(), "Profile Updated Successfully", Toast.LENGTH_SHORT).show();
                }
            })
            .addOnFailureListener(e -> {
                if (binding != null) {
                    binding.btnEditSave.setEnabled(true);
                    Toast.makeText(getContext(), "Update failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
    }

    private void updateUIForDisplayMode() {
        if (binding == null) return;
        binding.etEmail.setEnabled(false);
        binding.etPhone.setEnabled(false);
        binding.etEmail.setFocusable(false);
        binding.etPhone.setFocusable(false);
        binding.btnEditSave.setText("Edit Profile");
    }

    private void loadAdminData() {
        db.collection("admins").document(adminUsername).addSnapshotListener((documentSnapshot, error) -> {
            if (binding != null && documentSnapshot != null && documentSnapshot.exists()) {
                String name = documentSnapshot.getString("name");
                String email = documentSnapshot.getString("email");
                String phone = documentSnapshot.getString("phone");

                binding.tvAdminName.setText(name != null ? name : "Keshav Singh");
                
                if (!isEditMode) {
                    binding.etEmail.setText(email != null ? email : "");
                    binding.etPhone.setText(phone != null ? phone : "");
                }
            } else if (binding != null) {
                binding.tvAdminName.setText("Keshav Singh");
            }
        });
    }

    private void loadSystemStats() {
        db.collection("users").get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                if (binding != null) {
                    binding.tvTotalUsersCount.setText(String.valueOf(queryDocumentSnapshots.size()));
                }
            });

        db.collection("books").get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                if (binding != null) {
                    binding.tvTotalBooksCount.setText(String.valueOf(queryDocumentSnapshots.size()));
                }
            });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
