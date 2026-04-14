package com.example.myapplication.fragments.admin;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.myapplication.R;
import com.example.myapplication.adapters.UserAdapter;
import com.example.myapplication.databinding.FragmentUserSearchBinding;
import com.example.myapplication.models.User;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.List;

public class UserSearchFragment extends Fragment {
    private FragmentUserSearchBinding binding;
    private FirebaseFirestore db;
    private UserAdapter adapter;
    private List<User> allUsers = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentUserSearchBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = FirebaseFirestore.getInstance();
        
        adapter = new UserAdapter();
        binding.rvUsers.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvUsers.setAdapter(adapter);

        loadUsers();

        binding.etUserSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterUsers(s.toString());
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        adapter.setOnUserClickListener(user -> {
            Bundle bundle = new Bundle();
            bundle.putString("userId", user.getId());
            Navigation.findNavController(view).navigate(R.id.action_nav_user_search_to_nav_user_details, bundle);
        });
    }

    private void loadUsers() {
        binding.progressBar.setVisibility(View.VISIBLE);
        db.collection("users").whereEqualTo("role", "student")
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                if (binding == null) return;
                binding.progressBar.setVisibility(View.GONE);
                allUsers.clear();
                for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                    User u = doc.toObject(User.class);
                    u.setId(doc.getId());
                    allUsers.add(u);
                }
                adapter.setUserList(allUsers);
            });
    }

    private void filterUsers(String query) {
        List<User> filteredList = new ArrayList<>();
        String q = query.toLowerCase().trim();
        for (User user : allUsers) {
            if (user.getName().toLowerCase().contains(q) || 
                (user.getLibraryId() != null && user.getLibraryId().toLowerCase().contains(q))) {
                filteredList.add(user);
            }
        }
        adapter.setUserList(filteredList);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
