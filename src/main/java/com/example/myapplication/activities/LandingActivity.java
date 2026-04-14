package com.example.myapplication.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.example.myapplication.R;
import com.example.myapplication.databinding.ActivityLandingBinding;
import com.example.myapplication.utils.DataImporter;
import com.google.firebase.auth.FirebaseAuth;

public class LandingActivity extends AppCompatActivity {
    private ActivityLandingBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLandingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // FIX: Removed DataImporter.importLibraryData(this) from here
        // to prevent overwriting admin updates on every app start.
        // It should only run once if the database is empty.
        DataImporter.checkAndImportData(this);

        setupInitialStates();
        startEntranceAnimations();

        binding.btnLogin.setOnClickListener(v -> 
            startActivity(new Intent(LandingActivity.this, LoginActivity.class)));

        binding.btnRegister.setOnClickListener(v -> 
            startActivity(new Intent(LandingActivity.this, RegisterActivity.class)));

        binding.tvAdminLogin.setOnClickListener(v -> 
            startActivity(new Intent(LandingActivity.this, AdminLoginActivity.class)));
            
        // Check if user is already logged in
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        }
    }

    private void setupInitialStates() {
        ImageView[] books = {binding.book1, binding.book2, binding.book3, binding.book4};
        for (ImageView book : books) {
            book.setAlpha(0f);
            book.setScaleX(0.9f);
            book.setScaleY(0.9f);
        }

        String text = "Smart Library\nManager";
        SpannableString spannable = new SpannableString(text);
        int start = text.indexOf("Library");
        int end = start + "Library".length();
        if (start != -1) {
            spannable.setSpan(new ForegroundColorSpan(
                ContextCompat.getColor(this, R.color.primary)), 
                start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        binding.tvAppName.setText(spannable);

        binding.tvAppName.setAlpha(0f);
        binding.tvAppName.setTranslationY(20f);

        binding.buttonContainer.setAlpha(0f);
        binding.buttonContainer.setTranslationY(40f);
        
        binding.tvAdminLogin.setAlpha(0f);
    }

    private void startEntranceAnimations() {
        long duration = 800;
        DecelerateInterpolator decelerate = new DecelerateInterpolator();
        AccelerateDecelerateInterpolator smooth = new AccelerateDecelerateInterpolator();

        ImageView[] books = {binding.book1, binding.book2, binding.book3, binding.book4};
        for (int i = 0; i < books.length; i++) {
            books[i].animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(duration)
                .setStartDelay(i * 100)
                .setInterpolator(decelerate)
                .start();
        }

        binding.tvAppName.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(duration)
            .setStartDelay(400)
            .setInterpolator(smooth)
            .start();

        binding.buttonContainer.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(duration)
            .setStartDelay(600)
            .setInterpolator(smooth)
            .start();

        binding.tvAdminLogin.animate()
            .alpha(0.6f)
            .setDuration(1000)
            .setStartDelay(1000)
            .start();
    }
}
