package com.example.myapplication.fragments.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.example.myapplication.R;
import com.example.myapplication.databinding.FragmentIssueBookBinding;
import com.example.myapplication.models.Book;
import com.example.myapplication.models.Transaction;
import com.example.myapplication.models.User;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class IssueBookFragment extends Fragment {
    private FragmentIssueBookBinding binding;
    private FirebaseFirestore db;
    private List<User> userList = new ArrayList<>();
    private List<Book> bookList = new ArrayList<>();
    private User selectedUser;
    private Book selectedBook;
    private Date dueDate;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentIssueBookBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = FirebaseFirestore.getInstance();

        setupAutoSuggestions();
        calculateDefaultDueDate();

        binding.btnIssueBook.setOnClickListener(v -> issueBook());
    }

    private void calculateDefaultDueDate() {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, 15);
        dueDate = calendar.getTime();
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        binding.tvDueDateInfo.setText(sdf.format(dueDate));
    }

    private void setupAutoSuggestions() {
        db.collection("users").whereEqualTo("role", "student").get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                userList.clear();
                List<String> userDisplayList = new ArrayList<>();
                for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                    User u = doc.toObject(User.class);
                    u.setId(doc.getId());
                    userList.add(u);
                    userDisplayList.add(u.getLibraryId() + " - " + u.getName());
                }
                if (getContext() != null) {
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(), R.layout.item_dropdown, userDisplayList);
                    binding.actvUser.setAdapter(adapter);
                }
            });

        db.collection("books").whereEqualTo("type", "physical").get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                bookList.clear();
                List<String> bookDisplayList = new ArrayList<>();
                for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                    Book b = doc.toObject(Book.class);
                    b.setId(doc.getId());
                    if (b.getAvailableCopies() > 0) {
                        bookList.add(b);
                        bookDisplayList.add(b.getTitle());
                    }
                }
                if (getContext() != null) {
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(), R.layout.item_dropdown, bookDisplayList);
                    binding.actvBook.setAdapter(adapter);
                }
            });

        binding.actvUser.setOnItemClickListener((parent, view, position, id) -> {
            String selectedText = (String) parent.getItemAtPosition(position);
            for (User u : userList) {
                if ((u.getLibraryId() + " - " + u.getName()).equals(selectedText)) {
                    selectedUser = u;
                    break;
                }
            }
        });

        binding.actvBook.setOnItemClickListener((parent, view, position, id) -> {
            String selectedText = (String) parent.getItemAtPosition(position);
            for (Book b : bookList) {
                if (b.getTitle().equals(selectedText)) {
                    selectedBook = b;
                    break;
                }
            }
        });
    }

    private void issueBook() {
        if (selectedUser == null || selectedBook == null) {
            Toast.makeText(getContext(), "Please select a valid User and Book", Toast.LENGTH_SHORT).show();
            return;
        }

        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnIssueBook.setEnabled(false);

        // Check if user has already reached the limit of 3 books
        db.collection("transactions")
            .whereEqualTo("userId", selectedUser.getId())
            .whereEqualTo("status", "Borrowed")
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                if (queryDocumentSnapshots.size() >= 3) {
                    if (isAdded()) {
                        binding.progressBar.setVisibility(View.GONE);
                        binding.btnIssueBook.setEnabled(true);
                        Toast.makeText(getContext(), "Limit Exceeded: This user already has 3 books issued", Toast.LENGTH_LONG).show();
                    }
                } else {
                    performIssue();
                }
            })
            .addOnFailureListener(e -> {
                if (isAdded()) {
                    binding.progressBar.setVisibility(View.GONE);
                    binding.btnIssueBook.setEnabled(true);
                    Toast.makeText(getContext(), "Error checking limit: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
    }

    private void performIssue() {
        String transId = UUID.randomUUID().toString();
        Transaction transaction = new Transaction(transId, selectedUser.getId(), selectedBook.getId(), new Date(), dueDate, "Borrowed");

        db.collection("transactions").document(transId).set(transaction)
            .addOnSuccessListener(aVoid -> {
                db.collection("books").document(selectedBook.getId()).update("issuedCopies", FieldValue.increment(1));
                
                if (isAdded()) {
                    binding.progressBar.setVisibility(View.GONE);
                    Toast.makeText(getContext(), "Book Issued successfully", Toast.LENGTH_SHORT).show();
                    binding.actvUser.setText("");
                    binding.actvBook.setText("");
                    selectedUser = null;
                    selectedBook = null;
                    binding.btnIssueBook.setEnabled(true);
                    setupAutoSuggestions();
                }
            })
            .addOnFailureListener(e -> {
                if (isAdded()) {
                    binding.progressBar.setVisibility(View.GONE);
                    binding.btnIssueBook.setEnabled(true);
                    Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
