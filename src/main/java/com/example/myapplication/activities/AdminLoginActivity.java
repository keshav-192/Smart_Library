package com.example.myapplication.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.myapplication.databinding.ActivityAdminLoginBinding;
import com.example.myapplication.utils.PasswordHasher;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.HashMap;
import java.util.Map;

public class AdminLoginActivity extends AppCompatActivity {
    private ActivityAdminLoginBinding binding;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private static final String TAG = "AdminLogin";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        binding = ActivityAdminLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        
        binding.btnAdminLogin.setOnClickListener(v -> handleLogin());
    }

    private void handleLogin() {
        String username = binding.etAdminUsername.getText().toString().trim();
        String password = binding.etAdminPassword.getText().toString().trim();

        if (TextUtils.isEmpty(username) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, "Please enter both fields", Toast.LENGTH_SHORT).show();
            return;
        }

        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnAdminLogin.setEnabled(false);

        // 1. Search in 'admins' collection by 'username' field
        db.collection("admins")
            .whereEqualTo("username", username)
            .limit(1)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful() && !task.getResult().isEmpty()) {
                    QueryDocumentSnapshot doc = (QueryDocumentSnapshot) task.getResult().getDocuments().get(0);
                    attemptLogin(doc, password, "admins");
                } else {
                    // 2. Fallback: Search in 'users' collection with role 'admin'
                    db.collection("users")
                        .whereEqualTo("libraryId", username)
                        .whereEqualTo("role", "admin")
                        .limit(1)
                        .get()
                        .addOnCompleteListener(task2 -> {
                            if (task2.isSuccessful() && !task2.getResult().isEmpty()) {
                                QueryDocumentSnapshot doc2 = (QueryDocumentSnapshot) task2.getResult().getDocuments().get(0);
                                attemptLogin(doc2, password, "users");
                            } else {
                                onLoginFailed("Admin user not found. Check username/role.");
                            }
                        });
                }
            });
    }

    private void attemptLogin(QueryDocumentSnapshot doc, String inputPassword, String collection) {
        String email = doc.getString("email");
        String storedPassword = doc.getString("password"); // Some admins might have password in Firestore

        if (email == null) {
            onLoginFailed("Email not found in database for this admin.");
            return;
        }

        // Try Firebase Auth First (Best Practice)
        mAuth.signInWithEmailAndPassword(email.trim(), inputPassword)
            .addOnCompleteListener(this, task -> {
                if (task.isSuccessful()) {
                    Log.d(TAG, "Firebase Auth Success");
                    updateAdminMetadata(doc.getId(), collection);
                    navigateToDashboard();
                } else {
                    // EMERGENCY BYPASS: If Auth fails (e.g., due to SHA-1 mismatch or wrong Auth password)
                    // but the password matches what's in Firestore (Plain or Hashed)
                    if (storedPassword != null && !storedPassword.isEmpty()) {
                        String hashedInput = PasswordHasher.hashPassword(inputPassword);
                        if (inputPassword.equals(storedPassword) || hashedInput.equals(storedPassword)) {
                            Log.d(TAG, "Bypass Login: Password matched in Firestore");
                            updateAdminMetadata(doc.getId(), collection);
                            navigateToDashboard();
                            return;
                        }
                    }
                    
                    String error = task.getException() != null ? task.getException().getMessage() : "Invalid Password";
                    onLoginFailed("Login Failed: " + error);
                }
            });
    }

    private void onLoginFailed(String message) {
        if (binding == null) return;
        binding.progressBar.setVisibility(View.GONE);
        binding.btnAdminLogin.setEnabled(true);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void updateAdminMetadata(String docId, String collection) {
        Map<String, Object> update = new HashMap<>();
        update.put("lastLogin", com.google.firebase.Timestamp.now());
        db.collection(collection).document(docId).update(update);
    }

    private void navigateToDashboard() {
        Intent intent = new Intent(AdminLoginActivity.this, AdminMainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
