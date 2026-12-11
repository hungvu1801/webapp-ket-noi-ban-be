package com.hutech.matching.service;

import java.util.List;

/** Một hồ sơ trong trang Matching: ảnh, tên, tuổi, thành phố, mục tiêu và giới thiệu. */
public class SwipeCard {

    private final Long userId;
    private final String name;
    private final int age;
    private final String bio;
    private final String photoUrl;
    private final List<String> photoUrls;
    private final String city;
    private final String goalName;

    public SwipeCard(Long userId, String name, int age, String bio, List<String> photoUrls,
                     String city, String goalName) {
        this.userId = userId;
        this.name = name;
        this.age = age;
        this.bio = bio;
        this.photoUrls = photoUrls == null ? List.of() : List.copyOf(photoUrls);
        this.photoUrl = this.photoUrls.isEmpty() ? null : this.photoUrls.get(0);
        this.city = city;
        this.goalName = goalName;
    }

    public Long getUserId() { return userId; }

    public String getName() { return name; }
    public int getAge() { return age; }
    public String getBio() { return bio; }
    public String getPhotoUrl() { return photoUrl; }
    public List<String> getPhotoUrls() { return photoUrls; }
    public String getCity() { return city; }
    public String getGoalName() { return goalName; }
}
