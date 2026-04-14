package com.example.myapplication.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.example.myapplication.R;
import com.example.myapplication.databinding.ActivityLoginBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class LoginActivity extends AppCompatActivity {
    private ActivityLoginBinding binding;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        setupRegisterText();

        binding.btnLogin.setOnClickListener(v -> loginUser());
        
        binding.tvRegister.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
        });
    }

    private void setupRegisterText() {
        String text = "Don’t have an account? Register";
        SpannableString spannable = new SpannableString(text);
        int start = text.indexOf("Register");
        int end = start + "Register".length();
        
        if (start != -1) {
            spannable.setSpan(new ForegroundColorSpan(
                ContextCompat.getColor(this, R.color.primary)), 
                start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        binding.tvRegister.setText(spannable);
    }

    private void loginUser() {
        String libraryId = binding.etLibraryId.getText().toString().trim().toUpperCase();
        String password = binding.etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(libraryId)) {
            binding.tilLibraryId.setError("Library ID is required");
            return;
        } else {
            binding.tilLibraryId.setError(null);
        }
        
        if (TextUtils.isEmpty(password)) {
            binding.tilPassword.setError("Password is required");
            return;
        } else {
            binding.tilPassword.setError(null);
        }

        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnLogin.setEnabled(false);

        // Since Firebase Auth uses Email, we first find the email associated with this Library ID
        db.collection("users")
            .whereEqualTo("libraryId", libraryId)
            .limit(1)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null && !task.getResult().isEmpty()) {
                    String email = task.getResult().getDocuments().get(0).getString("email");
                    if (email != null) {
                        signInWithFirebase(email, password);
                    } else {
                        handleError("Invalid Credential");
                    }
                } else {
                    handleError("Invalid Credential");
                }
            });
    }

    private void signInWithFirebase(String email, String password) {
        mAuth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this, task -> {
                binding.progressBar.setVisibility(View.GONE);
                binding.btnLogin.setEnabled(true);
                if (task.isSuccessful()) {
                    startActivity(new Intent(LoginActivity.this, MainActivity.class));
                    finishAffinity();
                } else {
                    Toast.makeText(LoginActivity.this, "Invalid Credential",
                        Toast.LENGTH_SHORT).show();
                }
            });
    }

    private void handleError(String message) {
        binding.progressBar.setVisibility(View.GONE);
        binding.btnLogin.setEnabled(true);
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
