package com.example.myapplication.models;

import com.google.firebase.firestore.Exclude;

public class User {
    private String id;
    private String libraryId;
    private String name;
    private String dob;
    private String gender;
    private String phone;
    private String state;
    private String district;
    private String college;
    private String branch;
    private String email;
    private String role; // "student" or "admin"
    private String profileImageUrl;

    public User() {
        // Required for Firebase
    }

    public User(String id, String name, String email, String role) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.role = role;
    }

    public User(String id, String libraryId, String name, String dob, String gender, String phone,
                String state, String district, String college, String branch, String email, String role) {
        this.id = id;
        this.libraryId = libraryId;
        this.name = name;
        this.dob = dob;
        this.gender = gender;
        this.phone = phone;
        this.state = state;
        this.district = district;
        this.college = college;
        this.branch = branch;
        this.email = email;
        this.role = role;
    }

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getLibraryId() { return libraryId; }
    public void setLibraryId(String libraryId) { this.libraryId = libraryId; }
    
    @Exclude
    public String getRegNo() { return libraryId; }
    @Exclude
    public void setRegNo(String regNo) { this.libraryId = regNo; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDob() { return dob; }
    public void setDob(String dob) { this.dob = dob; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }
    public String getCollege() { return college; }
    public void setCollege(String college) { this.college = college; }
    public String getBranch() { return branch; }
    public void setBranch(String branch) { this.branch = branch; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getProfileImageUrl() { return profileImageUrl; }
    public void setProfileImageUrl(String profileImageUrl) { this.profileImageUrl = profileImageUrl; }
}
