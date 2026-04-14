package com.example.myapplication.utils;

import android.content.Context;
import android.util.Log;

import com.example.myapplication.models.Book;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DataImporter {
    private static final String TAG = "DataImporter";

    public static void checkAndImportData(Context context) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        // Only import if the books collection is empty
        db.collection("books").limit(1).get().addOnSuccessListener(snapshots -> {
            if (snapshots.isEmpty()) {
                Log.d(TAG, "Database empty, starting initial import...");
                importLibraryData(context);
            } else {
                Log.d(TAG, "Database already contains data, skipping import.");
            }
        });
    }

    public static void importLibraryData(Context context) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        Gson gson = new Gson();

        new Thread(() -> {
            try {
                InputStream isBooks = context.getAssets().open("books.json");
                Reader readerBooks = new InputStreamReader(isBooks);
                List<RawBook> rawBooks = gson.fromJson(readerBooks, new TypeToken<List<RawBook>>(){}.getType());
                readerBooks.close();

                InputStream isEbooks = context.getAssets().open("ebooks.json");
                Reader readerEbooks = new InputStreamReader(isEbooks);
                List<RawEbook> rawEbooks = gson.fromJson(readerEbooks, new TypeToken<List<RawEbook>>(){}.getType());
                readerEbooks.close();

                WriteBatch batch = db.batch();
                int opCount = 0;

                if (rawBooks != null) {
                    for (RawBook rb : rawBooks) {
                        Book book = new Book();
                        book.setTitle(rb.book_name);
                        book.setAuthor(rb.author);
                        book.setTotalCopies(rb.quantity);
                        book.setIssuedCopies(0);
                        book.setType("physical");
                        
                        String uniqueId = (rb.book_name + "_" + rb.author).toLowerCase().replaceAll("[^a-z0-9]", "_");
                        batch.set(db.collection("books").document(uniqueId), book);
                        
                        opCount++;
                        if (opCount >= 400) {
                            batch.commit();
                            batch = db.batch();
                            opCount = 0;
                        }
                    }
                }

                if (rawEbooks != null) {
                    for (RawEbook re : rawEbooks) {
                        Book book = new Book();
                        book.setTitle(re.ebook_name);
                        book.setEbookUrl(re.redirect_link);
                        book.setAuthor("Digital Library"); 
                        book.setType("ebook");
                        
                        String uniqueId = (re.ebook_name + "_ebook").toLowerCase().replaceAll("[^a-z0-9]", "_");
                        batch.set(db.collection("ebooks").document(uniqueId), book);
                        
                        opCount++;
                        if (opCount >= 400) {
                            batch.commit();
                            batch = db.batch();
                            opCount = 0;
                        }
                    }
                }

                if (opCount > 0) {
                    batch.commit().addOnSuccessListener(aVoid -> Log.d(TAG, "Library synchronized successfully"))
                                 .addOnFailureListener(e -> Log.e(TAG, "Sync failed", e));
                }

            } catch (Exception e) {
                Log.e(TAG, "Error importing data", e);
            }
        }).start();
    }

    public static void uploadColleges(Context context) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        Gson gson = new Gson();
        new Thread(() -> {
            try {
                InputStream is = context.getAssets().open("colleges.json");
                Reader reader = new InputStreamReader(is);
                List<CollegeData> rawList = gson.fromJson(reader, new TypeToken<List<CollegeData>>(){}.getType());
                reader.close();
                if (rawList == null || rawList.isEmpty()) return;
                Map<String, Map<String, List<String>>> groupedData = new HashMap<>();
                for (CollegeData data : rawList) {
                    if (data.state_name == null || data.district_name == null || data.college_name == null) continue;
                    groupedData.putIfAbsent(data.state_name, new HashMap<>());
                    Map<String, List<String>> districtMap = groupedData.get(data.state_name);
                    districtMap.putIfAbsent(data.district_name, new ArrayList<>());
                    districtMap.get(data.district_name).add(data.college_name);
                }
                WriteBatch batch = db.batch();
                int opCount = 0;
                for (Map.Entry<String, Map<String, List<String>>> stateEntry : groupedData.entrySet()) {
                    batch.set(db.collection("locations").document(stateEntry.getKey()), stateEntry.getValue());
                    opCount++;
                    if (opCount >= 400) {
                        batch.commit();
                        batch = db.batch();
                        opCount = 0;
                    }
                }
                if (opCount > 0) batch.commit();
            } catch (Exception e) {
                Log.e(TAG, "Error processing colleges", e);
            }
        }).start();
    }

    private static class RawBook {
        String book_name;
        String author;
        int quantity;
    }

    private static class RawEbook {
        String ebook_name;
        String redirect_link;
    }

    private static class CollegeData {
        String college_name;
        String district_name;
        String state_name;
    }
}
