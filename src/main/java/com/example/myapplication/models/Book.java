package com.example.myapplication.models;

import com.google.firebase.firestore.IgnoreExtraProperties;
import com.google.firebase.firestore.PropertyName;
import com.google.firebase.firestore.ServerTimestamp;
import java.util.Date;

@IgnoreExtraProperties
public class Book {
    private String id;
    private String title;
    private String author;
    private String type; // "physical" or "ebook"
    private String imageUrl;
    
    // For Physical Books
    private int totalCopies = 0;
    private int issuedCopies = 0;
    
    // For Ebooks
    private String ebookUrl;
    
    @ServerTimestamp
    private Date timestamp;

    public Book() {
        // Required for Firestore
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    @PropertyName("totalCopies")
    public int getTotalCopies() { return totalCopies; }
    
    @PropertyName("totalCopies")
    public void setTotalCopies(int totalCopies) { this.totalCopies = totalCopies; }

    @PropertyName("issuedCopies")
    public int getIssuedCopies() { return issuedCopies; }
    
    @PropertyName("issuedCopies")
    public void setIssuedCopies(int issuedCopies) { this.issuedCopies = issuedCopies; }

    // Fallback for "quantity" field name
    @PropertyName("quantity")
    public void setQuantity(int quantity) {
        if (this.totalCopies == 0) {
            this.totalCopies = quantity;
        }
    }

    @PropertyName("ebookUrl")
    public String getEbookUrl() { return ebookUrl; }
    
    @PropertyName("ebookUrl")
    public void setEbookUrl(String ebookUrl) { this.ebookUrl = ebookUrl; }

    public Date getTimestamp() { return timestamp; }
    public void setTimestamp(Date timestamp) { this.timestamp = timestamp; }

    // Logic helper
    public int getAvailableCopies() {
        return Math.max(0, totalCopies - issuedCopies);
    }

    public boolean isAvailable() {
        if ("ebook".equalsIgnoreCase(type)) return true;
        return getAvailableCopies() > 0;
    }
}
