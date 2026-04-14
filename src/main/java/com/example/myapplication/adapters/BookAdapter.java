package com.example.myapplication.adapters;

import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.example.myapplication.R;
import com.example.myapplication.databinding.ItemBookBinding;
import com.example.myapplication.models.Book;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class BookAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int VIEW_TYPE_BOOK = 0;
    private static final int VIEW_TYPE_FOOTER = 1;

    private final List<Book> bookList = new ArrayList<>();
    private final Set<String> fingerprints = new HashSet<>(); 
    private boolean isLastPage = false;
    private OnBookLongClickListener longClickListener;
    private OnBookClickListener clickListener;

    public interface OnBookLongClickListener {
        void onBookLongClick(Book book, int position);
    }

    public interface OnBookClickListener {
        void onBookClick(Book book, int position);
    }

    public void setOnBookLongClickListener(OnBookLongClickListener listener) {
        this.longClickListener = listener;
    }

    public void setOnBookClickListener(OnBookClickListener listener) {
        this.clickListener = listener;
    }

    public void setBookList(List<Book> newList) {
        this.bookList.clear();
        this.fingerprints.clear();
        if (newList != null) {
            for (Book book : newList) {
                String key = generateFingerprint(book);
                if (!fingerprints.contains(key)) {
                    this.bookList.add(book);
                    this.fingerprints.add(key);
                }
            }
        }
        notifyDataSetChanged();
    }

    public void removeBookAt(int position) {
        if (position >= 0 && position < bookList.size()) {
            Book removed = bookList.remove(position);
            fingerprints.remove(generateFingerprint(removed));
            notifyItemRemoved(position);
        }
    }

    public void updateBookAt(int position, Book book) {
        if (position >= 0 && position < bookList.size()) {
            bookList.set(position, book);
            notifyItemChanged(position);
        }
    }

    public void addBooks(List<Book> newBooks) {
        if (newBooks == null || newBooks.isEmpty()) return;
        
        int startPos = this.bookList.size();
        int addedCount = 0;
        
        for (Book book : newBooks) {
            String key = generateFingerprint(book);
            if (!fingerprints.contains(key)) {
                this.bookList.add(book);
                this.fingerprints.add(key);
                addedCount++;
            }
        }
        
        if (addedCount > 0) {
            notifyItemRangeInserted(startPos, addedCount);
        }
    }

    private String generateFingerprint(Book book) {
        if (book == null) return "";
        String title = book.getTitle() != null ? book.getTitle().toLowerCase().replaceAll("[^a-z0-9]", "") : "null";
        String author = book.getAuthor() != null ? book.getAuthor().toLowerCase().replaceAll("[^a-z0-9]", "") : "null";
        return title + "###" + author;
    }

    public void setLastPage(boolean lastPage) {
        this.isLastPage = lastPage;
        notifyItemChanged(bookList.size());
    }

    @Override
    public int getItemViewType(int position) {
        return (position < bookList.size()) ? VIEW_TYPE_BOOK : VIEW_TYPE_FOOTER;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == VIEW_TYPE_BOOK) {
            ItemBookBinding binding = ItemBookBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new BookViewHolder(binding);
        } else {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_end_of_list, parent, false);
            return new FooterViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof BookViewHolder) {
            BookViewHolder bookHolder = (BookViewHolder) holder;
            Book book = bookList.get(position);
            bookHolder.binding.tvBookTitle.setText(book.getTitle());
            bookHolder.binding.tvBookAuthor.setText(book.getAuthor());

            boolean isEbook = "ebook".equalsIgnoreCase(book.getType());

            if (isEbook) {
                bookHolder.binding.tvBookStatus.setVisibility(View.GONE);
                bookHolder.binding.btnRead.setVisibility(View.VISIBLE);
                bookHolder.binding.btnRead.setText("Open Ebook");
                bookHolder.binding.vBottomStrip.setBackgroundColor(ContextCompat.getColor(bookHolder.itemView.getContext(), R.color.green));
                
                View.OnClickListener openEbookListener = v -> {
                    String url = book.getEbookUrl();
                    if (url != null && !url.isEmpty()) {
                        if (!url.startsWith("http://") && !url.startsWith("https://")) {
                            url = "http://" + url;
                        }
                        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                        v.getContext().startActivity(intent);
                    }
                };
                bookHolder.binding.btnRead.setOnClickListener(openEbookListener);
                // Regular click
                bookHolder.itemView.setOnClickListener(v -> {
                    if (clickListener != null) {
                        clickListener.onBookClick(book, position);
                    } else {
                        openEbookListener.onClick(v);
                    }
                });
            } else {
                bookHolder.binding.btnRead.setVisibility(View.GONE);
                bookHolder.binding.tvBookStatus.setVisibility(View.VISIBLE);
                int available = book.getAvailableCopies();
                if (available > 0) {
                    bookHolder.binding.tvBookStatus.setText("Available: " + available);
                    bookHolder.binding.tvBookStatus.setTextColor(ContextCompat.getColor(bookHolder.itemView.getContext(), R.color.green));
                    bookHolder.binding.vBottomStrip.setBackgroundColor(ContextCompat.getColor(bookHolder.itemView.getContext(), R.color.primary));
                } else {
                    bookHolder.binding.tvBookStatus.setText("Out of Stock");
                    bookHolder.binding.tvBookStatus.setTextColor(ContextCompat.getColor(bookHolder.itemView.getContext(), R.color.red));
                    bookHolder.binding.vBottomStrip.setBackgroundColor(ContextCompat.getColor(bookHolder.itemView.getContext(), R.color.amber));
                }
                
                // Regular click
                bookHolder.itemView.setOnClickListener(v -> {
                    if (clickListener != null) {
                        clickListener.onBookClick(book, position);
                    }
                });
            }

            // Long click
            bookHolder.itemView.setOnLongClickListener(v -> {
                if (longClickListener != null) {
                    longClickListener.onBookLongClick(book, position);
                    return true;
                }
                return false;
            });
        } else if (holder instanceof FooterViewHolder) {
            FooterViewHolder footerHolder = (FooterViewHolder) holder;
            TextView tv = (TextView) footerHolder.itemView;
            if (isLastPage) {
                tv.setText("End of Library Catalog");
            } else {
                tv.setText("Searching more books...");
            }
        }
    }

    @Override
    public int getItemCount() {
        return bookList.isEmpty() ? 0 : bookList.size() + 1;
    }

    static class BookViewHolder extends RecyclerView.ViewHolder {
        ItemBookBinding binding;
        public BookViewHolder(ItemBookBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    static class FooterViewHolder extends RecyclerView.ViewHolder {
        public FooterViewHolder(View itemView) {
            super(itemView);
        }
    }
}
