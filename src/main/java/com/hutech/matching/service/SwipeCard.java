package com.hutech.matching.service;

/** Một hồ sơ trong trang Matching: ảnh, tên, tuổi, thành phố, mục tiêu và giới thiệu. */
public class SwipeCard {

    private final Long userId;
    private final String name;
    private final int age;
    private final String bio;
    private final String photoUrl;
    private final String city;
    private final String goalName;

    public SwipeCard(Long userId, String name, int age, String bio, String photoUrl,
                     String city, String goalName) {
        this.userId = userId;
        this.name = name;
        this.age = age;
        this.bio = bio;
        this.photoUrl = photoUrl;
        this.city = city;
        this.goalName = goalName;
    }

    public Long getUserId() { return userId; }

    public String getName() { return name; }
    public int getAge() { return age; }
    public String getBio() { return bio; }
    public String getPhotoUrl() { return photoUrl; }
    public String getCity() { return city; }
    public String getGoalName() { return goalName; }
}
