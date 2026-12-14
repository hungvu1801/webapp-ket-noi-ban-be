package com.hutech.matching.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "users")
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Username can not be blank")
    @Size(min = 3, max = 30, message = "Username must be from 3 to 30 characters")
    @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "Username can only use letters, digits, dot, _ and -")
    @Column(name = "username", length = 30, nullable = false, unique = true)
    private String username;

    @Column(name = "password", length = 255, nullable = false)
    private String password;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    @NotBlank(message = "Name can not be blank")
    @Size(max = 100, message = "Exceeded 100 characters")
    @Column(name = "full_name", length = 100, nullable = false)
    private String fullName;

    @NotBlank(message = "Email can not be blank")
    @Email(message = "Invalid Email")
    @Column(name = "email", length = 120, nullable = false, unique = true)
    private String email;

    @NotNull(message = "Please choose Gender")
    @Enumerated(EnumType.STRING)
    @Column(name = "gender", length = 10, nullable = false)
    private Gender gender;

    @NotNull(message = "Please add Date of Birth")
    @Past(message = "Date of Birth must be in the past")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @Column(name = "birth_date", nullable = false)
    private LocalDate birthDate;

    @Size(max = 60)
    @Column(name = "city", length = 60)
    private String city;

    @Size(max = 500, message = "Exceeded 500 characters")
    @Column(name = "bio", length = 500)
    private String bio;

    @Column(name = "enabled", nullable = false, columnDefinition = "TINYINT(1) NOT NULL DEFAULT 1")
    private boolean enabled = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // Quan hệ N:1 - nhiều người dùng cùng 1 mục tiêu. Cột khóa ngoại: goal_id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "goal_id")
    private RelationshipGoal goal;

    // Quan hệ 1:N - 1 người dùng có nhiều ảnh. Xóa user -> xóa luôn ảnh.
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Photo> photos = new ArrayList<>();

    // Trường tạm nhận goalId từ form, KHÔNG tạo cột trong CSDL
    @Transient
    @NotNull(message = "Please choose connected goal")
    private Integer goalId;

    /** Plain password from the form. Stored value is the BCrypt hash in password. */
    @Transient
    private String rawPassword;

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    /** Tuổi tính từ ngày sinh - không lưu xuống DB */
    @Transient
    public int getAge() {
        return birthDate == null ? 0 : Period.between(birthDate, LocalDate.now()).getYears();
    }

    /** Ảnh đang được chọn làm ảnh chính. Không lưu thêm cột. */
    @Transient
    public Photo getPrimaryPhoto() {
        if (photos == null || photos.isEmpty()) {
            return null;
        }
        for (Photo photo : photos) {
            if (photo.isPrimaryPhoto()) {
                return photo;
            }
        }
        return photos.get(0);
    }

    public void addPhoto(Photo photo) {
        photos.add(photo);
        photo.setUser(this);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public String getRawPassword() { return rawPassword; }
    public void setRawPassword(String rawPassword) { this.rawPassword = rawPassword; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Gender getGender() { return gender; }
    public void setGender(Gender gender) { this.gender = gender; }
    public LocalDate getBirthDate() { return birthDate; }
    public void setBirthDate(LocalDate birthDate) { this.birthDate = birthDate; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public RelationshipGoal getGoal() { return goal; }
    public void setGoal(RelationshipGoal goal) { this.goal = goal; }
    public List<Photo> getPhotos() { return photos; }
    public void setPhotos(List<Photo> photos) { this.photos = photos; }
    public Integer getGoalId() { return goalId; }
    public void setGoalId(Integer goalId) { this.goalId = goalId; }
}
