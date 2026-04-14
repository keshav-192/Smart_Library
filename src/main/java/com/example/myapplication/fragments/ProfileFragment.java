package com.example.myapplication.fragments;

import android.app.DatePickerDialog;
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
import com.example.myapplication.databinding.FragmentProfileBinding;
import com.example.myapplication.models.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class ProfileFragment extends Fragment {
    private FragmentProfileBinding binding;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private boolean isEditing = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        setupDOBPicker();
        loadProfileData();

        binding.btnLogout.setOnClickListener(v -> {
            mAuth.signOut();
            startActivity(new Intent(getActivity(), LandingActivity.class));
            if (getActivity() != null) {
                getActivity().finishAffinity();
            }
        });

        binding.btnEditSave.setOnClickListener(v -> toggleEditMode());
    }

    private void setupDOBPicker() {
        binding.etDOB.setOnClickListener(v -> {
            if (isEditing) {
                showDatePicker();
            }
        });
    }

    private void showDatePicker() {
        final Calendar c = Calendar.getInstance();
        int year = c.get(Calendar.YEAR);
        int month = c.get(Calendar.MONTH);
        int day = c.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(requireContext(),
                (view, year1, monthOfYear, dayOfMonth) -> {
                    String selectedDate = String.format(Locale.getDefault(), "%02d/%02d/%d", dayOfMonth, (monthOfYear + 1), year1);
                    binding.etDOB.setText(selectedDate);
                }, year, month, day);
        
        // Set Maximum Date to 10 years ago from today
        Calendar maxDate = Calendar.getInstance();
        maxDate.add(Calendar.YEAR, -10);
        datePickerDialog.getDatePicker().setMaxDate(maxDate.getTimeInMillis());
        
        datePickerDialog.show();
    }

    private void toggleEditMode() {
        if (isEditing) {
            saveProfileData();
        } else {
            isEditing = true;
            binding.etDOB.setFocusableInTouchMode(true);
            binding.etEmail.setFocusableInTouchMode(true);
            binding.etPhone.setFocusableInTouchMode(true);
            binding.etDOB.setEnabled(true);
            binding.etEmail.setEnabled(true);
            binding.etPhone.setEnabled(true);
            binding.btnEditSave.setText("Save Profile");
            binding.etDOB.requestFocus();
            Toast.makeText(getContext(), "Editing enabled", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean isValidEmailDomain(String email) {
        if (TextUtils.isEmpty(email)) return false;
        String lowerEmail = email.toLowerCase();
        return lowerEmail.endsWith("@gmail.com") || 
               lowerEmail.endsWith("@yahoo.com") || 
               lowerEmail.endsWith(".edu") || 
               lowerEmail.endsWith(".ac.in");
    }

    private boolean isValidMobile(String phone) {
        return phone != null && phone.length() == 10 && phone.matches("[6-9][0-9]{9}");
    }

    private void saveProfileData() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) return;

        String dob = binding.etDOB.getText().toString().trim();
        String email = binding.etEmail.getText().toString().trim();
        String phone = binding.etPhone.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            Toast.makeText(getContext(), "Email is required", Toast.LENGTH_SHORT).show();
            return;
        } else if (!isValidEmailDomain(email)) {
            Toast.makeText(getContext(), "Please use @gmail.com, @yahoo.com or institutional email", Toast.LENGTH_LONG).show();
            return;
        }

        if (!isValidMobile(phone)) {
            Toast.makeText(getContext(), "Invalid phone: Must be 10 digits starting with 6-9", Toast.LENGTH_LONG).show();
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("dob", dob);
        updates.put("email", email);
        updates.put("phone", phone);

        db.collection("users").document(currentUser.getUid())
                .set(updates, SetOptions.merge())
                .addOnSuccessListener(aVoid -> {
                    if (binding != null && isAdded()) {
                        isEditing = false;
                        updateUIForDisplayMode();
                        binding.btnEditSave.setText("Edit Profile");
                        Toast.makeText(getContext(), "Profile updated successfully", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    if (binding != null && isAdded()) {
                        Toast.makeText(getContext(), "Failed to update profile", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void updateUIForDisplayMode() {
        binding.etDOB.setFocusable(false);
        binding.etEmail.setFocusable(false);
        binding.etPhone.setFocusable(false);
        binding.etDOB.setEnabled(false);
        binding.etEmail.setEnabled(false);
        binding.etPhone.setEnabled(false);
    }

    private void loadProfileData() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) return;
        
        String userId = currentUser.getUid();
        db.collection("users").document(userId).addSnapshotListener((documentSnapshot, error) -> {
            if (binding != null && documentSnapshot != null && documentSnapshot.exists()) {
                User user = documentSnapshot.toObject(User.class);
                if (user != null) {
                    binding.tvProfileName.setText(user.getName());
                    binding.tvProfileRegNo.setText("Library ID: " + (user.getLibraryId() != null ? user.getLibraryId() : "N/A"));
                    binding.tvBranch.setText(user.getBranch() != null ? user.getBranch() : "Not Set");
                    binding.tvCollege.setText(user.getCollege() != null ? user.getCollege() : "Not Set");
                    
                    if (!isEditing) {
                        binding.etDOB.setText(user.getDob() != null ? user.getDob() : "");
                        binding.etEmail.setText(user.getEmail() != null ? user.getEmail() : "");
                        binding.etPhone.setText(user.getPhone() != null ? user.getPhone() : "");
                    }
                }
            }
        });

        // Count books issued
        db.collection("transactions")
            .whereEqualTo("userId", userId)
            .whereEqualTo("status", "Borrowed")
            .addSnapshotListener((value, error) -> {
                if (binding != null && value != null) {
                    binding.tvToReturn.setText(String.valueOf(value.size()));
                }
            });

        db.collection("transactions")
            .whereEqualTo("userId", userId)
            .addSnapshotListener((value, error) -> {
                if (binding != null && value != null) {
                    binding.tvTotalIssued.setText(String.valueOf(value.size()));
                }
            });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
