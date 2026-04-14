package com.example.myapplication.activities;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.util.Log;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.example.myapplication.R;
import com.example.myapplication.databinding.ActivityRegisterBinding;
import com.example.myapplication.models.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;
import com.google.gson.reflect.TypeToken;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {
    private static final String TAG = "RegisterActivity";
    private ActivityRegisterBinding binding;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private Calendar calendar;

    private List<String> stateList = new ArrayList<>();
    private Map<String, List<String>> districtCollegeMap = new HashMap<>();
    private Map<String, Map<String, List<String>>> fullLocationData = new HashMap<>();

    private int dropdownLayout = R.layout.item_dropdown;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        calendar = Calendar.getInstance();

        setupInitialState();
        loadDataFromAssets();
        setupDatePicker();
        setupLoginLink();
        setupOnFocusValidation();

        binding.btnRegister.setOnClickListener(v -> handleRegistration());
        
        String[] genders = {"Male", "Female", "Other"};
        ArrayAdapter<String> genderAdapter = new ArrayAdapter<>(this, dropdownLayout, genders);
        binding.actvGender.setAdapter(genderAdapter);
        binding.actvGender.setOnClickListener(v -> binding.actvGender.showDropDown());
        
        startEntranceAnimations();
    }

    private void setupOnFocusValidation() {
        binding.etName.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                String name = binding.etName.getText().toString().trim();
                if (!TextUtils.isEmpty(name)) {
                    if (!isValidName(name)) {
                        binding.tilName.setError("Only letters and spaces allowed");
                    } else {
                        binding.tilName.setError(null);
                        binding.etName.setText(capitalizeName(name));
                    }
                }
            }
        });

        binding.etPhone.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                String phone = binding.etPhone.getText().toString().trim();
                if (!TextUtils.isEmpty(phone) && !isValidMobile(phone)) {
                    binding.tilPhone.setError("Invalid: 10 digits starting with 6-9");
                } else {
                    binding.tilPhone.setError(null);
                }
            }
        });

        binding.etEmail.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                String email = binding.etEmail.getText().toString().trim();
                if (!TextUtils.isEmpty(email) && !isValidEmailDomain(email)) {
                    binding.tilEmail.setError("Use @gmail.com, @yahoo.com or institutional email");
                } else {
                    binding.tilEmail.setError(null);
                }
            }
        });

        binding.etPassword.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                String pass = binding.etPassword.getText().toString().trim();
                if (!TextUtils.isEmpty(pass) && !isValidPassword(pass)) {
                    binding.tilPassword.setError("Must contain A-Z, a-z, 0-9 & special char");
                } else {
                    binding.tilPassword.setError(null);
                }
            }
        });

        TextWatcher clearErrorWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                if (getCurrentFocus() != null) {
                    View focused = getCurrentFocus();
                    if (focused == binding.etName) binding.tilName.setError(null);
                    if (focused == binding.etPhone) binding.tilPhone.setError(null);
                    if (focused == binding.etEmail) binding.tilEmail.setError(null);
                    if (focused == binding.etPassword) binding.tilPassword.setError(null);
                }
            }
        };
        binding.etName.addTextChangedListener(clearErrorWatcher);
        binding.etPhone.addTextChangedListener(clearErrorWatcher);
        binding.etEmail.addTextChangedListener(clearErrorWatcher);
        binding.etPassword.addTextChangedListener(clearErrorWatcher);
    }

    private boolean isValidName(String name) {
        return name != null && name.matches("^[a-zA-Z\\s]+$");
    }

    private String capitalizeName(String name) {
        if (TextUtils.isEmpty(name)) return name;
        String[] words = name.toLowerCase().split("\\s+");
        StringBuilder capitalized = new StringBuilder();
        for (String word : words) {
            if (word.length() > 0) {
                capitalized.append(Character.toUpperCase(word.charAt(0)))
                           .append(word.substring(1)).append(" ");
            }
        }
        return capitalized.toString().trim();
    }

    private void setupInitialState() {
        binding.btnRegister.setBackgroundResource(R.drawable.bg_gradient_button);
    }

    private void setupLoginLink() {
        String text = "Already have an account? Login";
        SpannableString spannable = new SpannableString(text);
        int start = text.indexOf("Login");
        int end = start + "Login".length();
        
        if (start != -1) {
            spannable.setSpan(new ForegroundColorSpan(
                ContextCompat.getColor(this, R.color.primary)), 
                start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        binding.tvLoginLink.setText(spannable);
        binding.tvLoginLink.setOnClickListener(v -> finish());
    }

    private void startEntranceAnimations() {
        View[] sections = {
            binding.tvRegisterTitle, binding.tvRegisterSub,
            binding.cardBasic, binding.cardContact, binding.cardEducation,
            binding.cardSecurity, binding.btnRegister, binding.tvLoginLink
        };

        for (View view : sections) {
            view.setAlpha(0f);
            view.setTranslationY(40f);
        }

        long delay = 100;
        for (int i = 0; i < sections.length; i++) {
            sections[i].animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(600)
                .setStartDelay(i * delay)
                .setInterpolator(new DecelerateInterpolator())
                .start();
        }
    }

    private void loadDataFromAssets() {
        binding.progressBar.setVisibility(View.VISIBLE);
        new Thread(() -> {
            try {
                InputStream is = getAssets().open("colleges.json");
                Gson gson = new Gson();
                Type listType = new TypeToken<List<CollegeJson>>() {}.getType();
                List<CollegeJson> allColleges = gson.fromJson(new InputStreamReader(is), listType);
                is.close();

                if (allColleges == null) {
                    Log.e(TAG, "JSON parsing returned null");
                    return;
                }

                Map<String, Map<String, List<String>>> groupedData = new HashMap<>();
                for (CollegeJson c : allColleges) {
                    if (c == null) continue;
                    if (TextUtils.isEmpty(c.stateName) || TextUtils.isEmpty(c.districtName) || 
                        TextUtils.isEmpty(c.collegeName) || 
                        c.collegeName.equalsIgnoreCase("College Name") ||
                        c.stateName.equalsIgnoreCase("State") ||
                        c.stateName.equalsIgnoreCase("state_name")) continue;
                    
                    String state = c.stateName.trim();
                    String district = c.districtName.trim();
                    String college = c.collegeName.trim();

                    if (!groupedData.containsKey(state)) {
                        groupedData.put(state, new HashMap<>());
                    }
                    Map<String, List<String>> districts = groupedData.get(state);
                    if (!districts.containsKey(district)) {
                        districts.put(district, new ArrayList<>());
                    }
                    districts.get(district).add(college);
                }

                runOnUiThread(() -> {
                    fullLocationData = groupedData;
                    stateList.clear();
                    stateList.addAll(fullLocationData.keySet());
                    Collections.sort(stateList);
                    
                    if (!stateList.isEmpty()) {
                        setupStateSpinner();
                    }
                    binding.progressBar.setVisibility(View.GONE);
                });

            } catch (Exception e) {
                Log.e(TAG, "Error loading JSON from assets", e);
                runOnUiThread(() -> {
                    binding.progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Error loading college data", Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }

    private void setupStateSpinner() {
        ArrayAdapter<String> stateAdapter = new ArrayAdapter<>(this, dropdownLayout, stateList);
        binding.actvState.setAdapter(stateAdapter);
        binding.actvState.setOnClickListener(v -> binding.actvState.showDropDown());

        binding.actvState.setOnItemClickListener((parent, view, position, id) -> {
            String selectedState = (String) parent.getItemAtPosition(position);
            loadDistrictsAndColleges(selectedState);
            binding.actvDistrict.setText("", false);
            binding.actvCollege.setText("", false);
        });
    }

    private void loadDistrictsAndColleges(String stateName) {
        districtCollegeMap = fullLocationData.get(stateName);
        if (districtCollegeMap == null) districtCollegeMap = new HashMap<>();
        setupDistrictSpinner();
    }

    private void setupDistrictSpinner() {
        List<String> districts = new ArrayList<>(districtCollegeMap.keySet());
        Collections.sort(districts);
        ArrayAdapter<String> districtAdapter = new ArrayAdapter<>(this, dropdownLayout, districts);
        binding.actvDistrict.setAdapter(districtAdapter);
        binding.actvDistrict.setOnClickListener(v -> binding.actvDistrict.showDropDown());

        binding.actvDistrict.setOnItemClickListener((parent, view, position, id) -> {
            String selectedDistrict = (String) parent.getItemAtPosition(position);
            setupCollegeSpinner(selectedDistrict);
            binding.actvCollege.setText("", false);
        });
    }

    private void setupCollegeSpinner(String districtName) {
        List<String> colleges = districtCollegeMap.get(districtName);
        if (colleges != null) {
            Collections.sort(colleges);
            ArrayAdapter<String> collegeAdapter = new ArrayAdapter<>(this, dropdownLayout, colleges);
            binding.actvCollege.setAdapter(collegeAdapter);
            binding.actvCollege.setOnClickListener(v -> binding.actvCollege.showDropDown());
        }
    }

    private void setupDatePicker() {
        DatePickerDialog.OnDateSetListener dateSetListener = (view, year, month, dayOfMonth) -> {
            calendar.set(Calendar.YEAR, year);
            calendar.set(Calendar.MONTH, month);
            calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
            updateDobLabel();
        };

        binding.etDob.setOnClickListener(v -> {
            DatePickerDialog dialog = new DatePickerDialog(RegisterActivity.this, dateSetListener,
                    calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH));
            Calendar maxDate = Calendar.getInstance();
            maxDate.add(Calendar.YEAR, -10);
            dialog.getDatePicker().setMaxDate(maxDate.getTimeInMillis());
            dialog.show();
        });
    }

    private void updateDobLabel() {
        String myFormat = "dd/MM/yyyy";
        SimpleDateFormat sdf = new SimpleDateFormat(myFormat, Locale.US);
        binding.etDob.setText(sdf.format(calendar.getTime()));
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

    private boolean isValidPassword(String password) {
        String passwordPattern = "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=!])(?=\\S+$).{6,}$";
        return password != null && password.matches(passwordPattern);
    }

    private void handleRegistration() {
        String name = getText(binding.etName);
        String dob = getText(binding.etDob);
        String gender = getText(binding.actvGender);
        String phone = getText(binding.etPhone);
        String state = getText(binding.actvState);
        String district = getText(binding.actvDistrict);
        String college = getText(binding.actvCollege);
        String branch = getText(binding.etBranch);
        String email = getText(binding.etEmail);
        String password = getText(binding.etPassword);
        String confirmPassword = getText(binding.etConfirmPassword);

        if (!isValidName(name)) { binding.tilName.setError("Only letters allowed"); return; }
        if (TextUtils.isEmpty(dob)) { binding.tilDob.setError("Required"); return; }
        if (TextUtils.isEmpty(gender)) { binding.tilGender.setError("Required"); return; }
        
        if (!isValidMobile(phone)) {
            binding.tilPhone.setError("Invalid: 10 digits starting with 6-9");
            return;
        }

        if (TextUtils.isEmpty(state)) { binding.tilState.setError("Required"); return; }
        if (TextUtils.isEmpty(district)) { binding.tilDistrict.setError("Required"); return; }
        if (TextUtils.isEmpty(college)) { binding.tilCollege.setError("Required"); return; }
        if (TextUtils.isEmpty(branch)) { binding.tilBranch.setError("Required"); return; }
        
        if (!isValidEmailDomain(email)) {
            binding.tilEmail.setError("Invalid domain");
            return;
        }

        if (!isValidPassword(password)) {
            binding.tilPassword.setError("Weak password");
            return;
        }

        if (!password.equals(confirmPassword)) { binding.tilConfirmPassword.setError("Passwords do not match"); return; }

        clearErrors();
        registerInFirebase(email, password, name, dob, gender, phone, state, district, college, branch);
    }

    private String getText(android.widget.TextView view) {
        return view.getText() != null ? view.getText().toString().trim() : "";
    }

    private void clearErrors() {
        binding.tilName.setError(null);
        binding.tilDob.setError(null);
        binding.tilGender.setError(null);
        binding.tilPhone.setError(null);
        binding.tilState.setError(null);
        binding.tilDistrict.setError(null);
        binding.tilCollege.setError(null);
        binding.tilBranch.setError(null);
        binding.tilEmail.setError(null);
        binding.tilPassword.setError(null);
        binding.tilConfirmPassword.setError(null);
    }

    private void registerInFirebase(String email, String password, String name, String dob, String gender, 
                                  String phone, String state, String district, String college, String branch) {
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnRegister.setEnabled(false);

        mAuth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this, task -> {
                if (task.isSuccessful()) {
                    generateLibraryIdAndSave(name, dob, gender, phone, state, district, college, branch, email);
                } else {
                    binding.progressBar.setVisibility(View.GONE);
                    binding.btnRegister.setEnabled(true);
                    String error = task.getException() != null ? task.getException().getMessage() : "Authentication failed";
                    Toast.makeText(this, "Auth Failed: " + error, Toast.LENGTH_SHORT).show();
                }
            });
    }

    private void generateLibraryIdAndSave(String name, String dob, String gender, String phone, 
                                        String state, String district, String college, String branch, String email) {
        
        db.collection("users")
                .orderBy("libraryId", Query.Direction.DESCENDING)
                .limit(1)
                .get()
                .addOnCompleteListener(task -> {
                    String newLibId = "LIB26001";
                    if (task.isSuccessful() && task.getResult() != null && !task.getResult().isEmpty()) {
                        String lastId = task.getResult().getDocuments().get(0).getString("libraryId");
                        if (lastId != null && lastId.startsWith("LIB26")) {
                            try {
                                int seq = Integer.parseInt(lastId.substring(5)) + 1;
                                newLibId = String.format(Locale.US, "LIB26%03d", seq);
                            } catch (Exception e) {
                                Log.e(TAG, "Parsing ID failed", e);
                            }
                        }
                    }
                    saveUserToFirestore(newLibId, name, dob, gender, phone, state, district, college, branch, email);
                });
    }

    private void saveUserToFirestore(String libId, String name, String dob, String gender, String phone, 
                                   String state, String district, String college, String branch, String email) {
        
        String uid = mAuth.getCurrentUser().getUid();
        User user = new User(uid, name, email, "student");
        user.setLibraryId(libId);
        user.setDob(dob);
        user.setGender(gender);
        user.setPhone(phone);
        user.setState(state);
        user.setDistrict(district);
        user.setCollege(college);
        user.setBranch(branch);

        db.collection("users").document(uid).set(user)
            .addOnSuccessListener(aVoid -> {
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(this, "Registration Successful! ID: " + libId, Toast.LENGTH_LONG).show();
                startActivity(new Intent(this, LandingActivity.class));
                finish();
            })
            .addOnFailureListener(e -> {
                binding.progressBar.setVisibility(View.GONE);
                binding.btnRegister.setEnabled(true);
                Toast.makeText(this, "Firestore Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
    }

    private static class CollegeJson {
        @SerializedName("state_name") String stateName;
        @SerializedName("district_name") String districtName;
        @SerializedName("college_name") String collegeName;
    }
}
