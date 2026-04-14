package com.example.myapplication.fragments;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.myapplication.adapters.BookAdapter;
import com.example.myapplication.databinding.FragmentCatalogBinding;
import com.example.myapplication.models.Book;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CatalogFragment extends Fragment {
    private FragmentCatalogBinding binding;
    private FirebaseFirestore db;
    private BookAdapter adapter;
    private List<Book> displayBooks = new ArrayList<>();
    
    private String currentCollection = "books";
    private boolean isSearching = false;
    private String userRole = "student";
    private ListenerRegistration catalogListener;

    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable searchRunnable;
    private final ExecutorService searchExecutor = Executors.newSingleThreadExecutor();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentCatalogBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = FirebaseFirestore.getInstance();
        
        if (getActivity() != null && getActivity().getClass().getSimpleName().contains("Admin")) {
            userRole = "admin";
        }

        checkUserRole();
        setupRecyclerView();
        startRealTimeListener("books");

        binding.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                String selected = tab.getPosition() == 0 ? "books" : "ebooks";
                if (!selected.equals(currentCollection)) {
                    currentCollection = selected;
                    binding.etSearch.setText("");
                    startRealTimeListener(currentCollection);
                }
            }
            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}
            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });

        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (searchRunnable != null) searchHandler.removeCallbacks(searchRunnable);
                String query = s.toString();
                searchRunnable = () -> performSearch(query);
                searchHandler.postDelayed(searchRunnable, 300);
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void checkUserRole() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid != null) {
            db.collection("users").document(uid).get().addOnSuccessListener(doc -> {
                if (doc.exists()) {
                    userRole = doc.getString("role");
                    if (adapter != null) adapter.notifyDataSetChanged();
                }
            });
        }
    }

    private void setupRecyclerView() {
        adapter = new BookAdapter();
        binding.rvBooks.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvBooks.setAdapter(adapter);

        adapter.setOnBookClickListener((book, position) -> {
            if ("admin".equalsIgnoreCase(userRole)) showAdminActionDialog(book);
        });
    }

    private void startRealTimeListener(String collectionName) {
        if (catalogListener != null) catalogListener.remove();

        binding.progressBar.setVisibility(View.VISIBLE);
        catalogListener = db.collection(collectionName)
            .orderBy("title")
            .addSnapshotListener((snapshots, e) -> {
                if (binding == null) return;
                binding.progressBar.setVisibility(View.GONE);

                if (e != null) {
                    Toast.makeText(getContext(), "Error loading catalog", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (snapshots != null) {
                    List<Book> items = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        Book book = doc.toObject(Book.class);
                        if (collectionName.equals("ebooks") && "Unknown".equalsIgnoreCase(book.getAuthor())) continue;
                        book.setId(doc.getId());
                        book.setType(collectionName.equals("ebooks") ? "ebook" : "physical");
                        items.add(book);
                    }

                    // For display, we merge counts only for Students
                    if ("admin".equalsIgnoreCase(userRole)) {
                        displayBooks = items;
                    } else {
                        displayBooks = aggregateForStudents(items);
                    }

                    if (!isSearching) {
                        adapter.setBookList(displayBooks);
                        adapter.setLastPage(true);
                        updateNoResultsVisibility(displayBooks.isEmpty());
                    } else {
                        performSearch(binding.etSearch.getText().toString());
                    }
                }
            });
    }

    private List<Book> aggregateForStudents(List<Book> rawList) {
        Map<String, Book> mergeMap = new LinkedHashMap<>();
        for (Book b : rawList) {
            String key = getFingerprint(b);
            if (mergeMap.containsKey(key)) {
                Book existing = mergeMap.get(key);
                existing.setTotalCopies(existing.getTotalCopies() + b.getTotalCopies());
                existing.setIssuedCopies(existing.getIssuedCopies() + b.getIssuedCopies());
            } else {
                // Clone the book to avoid modifying the original list object
                Book clone = new Book();
                clone.setId(b.getId());
                clone.setTitle(b.getTitle());
                clone.setAuthor(b.getAuthor());
                clone.setType(b.getType());
                clone.setTotalCopies(b.getTotalCopies());
                clone.setIssuedCopies(b.getIssuedCopies());
                clone.setEbookUrl(b.getEbookUrl());
                mergeMap.put(key, clone);
            }
        }
        return new ArrayList<>(mergeMap.values());
    }

    private void showAdminActionDialog(Book book) {
        String[] options = {"Update Total Quantity", "Edit Book Details", "Remove Book Entirely"};
        new AlertDialog.Builder(requireContext())
                .setTitle("Manage: " + book.getTitle())
                .setItems(options, (dialog, which) -> {
                    if (which == 0) showUpdateQuantityDialog(book);
                    else if (which == 1) showEditDetailsDialog(book);
                    else showRemoveBookConfirmation(book);
                })
                .show();
    }

    private void showUpdateQuantityDialog(Book book) {
        final EditText input = new EditText(requireContext());
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint("Current total: " + book.getTotalCopies());
        
        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(60, 20, 60, 0);
        input.setLayoutParams(lp);
        container.addView(input);

        new AlertDialog.Builder(requireContext())
                .setTitle("Update Quantity")
                .setMessage("Enter new total copies for this specific entry:")
                .setView(container)
                .setPositiveButton("Update", (dialog, which) -> {
                    String val = input.getText().toString();
                    if (!val.isEmpty()) {
                        int newTotal = Integer.parseInt(val);
                        db.collection(currentCollection).document(book.getId())
                            .update("totalCopies", newTotal)
                            .addOnSuccessListener(v -> Toast.makeText(getContext(), "Quantity updated", Toast.LENGTH_SHORT).show());
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showEditDetailsDialog(Book book) {
        View view = LayoutInflater.from(getContext()).inflate(com.example.myapplication.R.layout.dialog_edit_book, null);
        EditText etTitle = view.findViewById(com.example.myapplication.R.id.etEditTitle);
        EditText etAuthor = view.findViewById(com.example.myapplication.R.id.etEditAuthor);
        
        etTitle.setText(book.getTitle());
        etAuthor.setText(book.getAuthor());

        new AlertDialog.Builder(requireContext())
                .setTitle("Edit Details")
                .setView(view)
                .setPositiveButton("Save", (dialog, which) -> {
                    String nt = etTitle.getText().toString().trim();
                    String na = etAuthor.getText().toString().trim();
                    if (!nt.isEmpty() && !na.isEmpty()) {
                        Map<String, Object> up = new HashMap<>();
                        up.put("title", nt);
                        up.put("author", na);
                        db.collection(currentCollection).document(book.getId()).update(up);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showRemoveBookConfirmation(Book book) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Remove Book")
                .setMessage("Delete this book entry permanently?")
                .setPositiveButton("Remove", (dialog, which) -> db.collection(currentCollection).document(book.getId()).delete())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private String getFingerprint(Book book) {
        if (book == null) return "";
        return (book.getTitle() != null ? book.getTitle().toLowerCase().trim() : "") + "_" + 
               (book.getAuthor() != null ? book.getAuthor().toLowerCase().trim() : "");
    }

    private void performSearch(String query) {
        String q = query.toLowerCase().trim();
        if (q.isEmpty()) {
            isSearching = false;
            adapter.setBookList(new ArrayList<>(displayBooks));
            updateNoResultsVisibility(displayBooks.isEmpty());
            return;
        }

        isSearching = true;
        searchExecutor.execute(() -> {
            List<Book> results = new ArrayList<>();
            for (Book book : displayBooks) {
                if ((book.getTitle() != null && book.getTitle().toLowerCase().contains(q)) || 
                    (book.getAuthor() != null && book.getAuthor().toLowerCase().contains(q))) {
                    results.add(book);
                }
            }
            new Handler(Looper.getMainLooper()).post(() -> {
                if (binding == null || !isSearching) return;
                adapter.setBookList(results);
                updateNoResultsVisibility(results.isEmpty());
            });
        });
    }

    private void updateNoResultsVisibility(boolean isEmpty) {
        if (binding != null) {
            binding.tvNoResults.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
            binding.rvBooks.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (catalogListener != null) catalogListener.remove();
        searchExecutor.shutdown();
        binding = null;
    }
}
