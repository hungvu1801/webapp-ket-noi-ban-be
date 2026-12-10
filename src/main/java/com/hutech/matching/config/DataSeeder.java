package com.hutech.matching.config;

import com.hutech.matching.model.AppUser;
import com.hutech.matching.model.Gender;
import com.hutech.matching.model.Photo;
import com.hutech.matching.model.RelationshipGoal;
import com.hutech.matching.model.Role;
import com.hutech.matching.repository.RelationshipGoalRepository;
import com.hutech.matching.repository.RoleRepository;
import com.hutech.matching.repository.UserRepository;
import com.hutech.matching.service.PhotoStorage;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

/** Tạo dữ liệu mẫu khi bảng còn trống (chạy 1 lần lúc khởi động). */
@Component
@Profile("!test")
@Order(0)
public class DataSeeder implements CommandLineRunner {

    private final RelationshipGoalRepository goalRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final PhotoStorage photoStorage;

    public DataSeeder(RelationshipGoalRepository goalRepository, UserRepository userRepository,
                      RoleRepository roleRepository, PasswordEncoder passwordEncoder,
                      PhotoStorage photoStorage) {
        this.goalRepository = goalRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.photoStorage = photoStorage;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (goalRepository.count() > 0) return;

        Role userRole = roleRepository.save(new Role(Role.USER));
        Role adminRole = roleRepository.save(new Role(Role.ADMIN));

        RelationshipGoal serious = goalRepository.save(new RelationshipGoal("Mối quan hệ nghiêm túc", "Tìm người yêu lâu dài"));
        RelationshipGoal friends = goalRepository.save(new RelationshipGoal("Kết bạn mới", "Mở rộng các mối quan hệ"));
        RelationshipGoal unsure  = goalRepository.save(new RelationshipGoal("Chưa xác định", "Tìm hiểu trước rồi tính"));
        goalRepository.save(new RelationshipGoal("Bạn đồng hành du lịch", "Tìm bạn cùng đi du lịch"));

        String userPassword = passwordEncoder.encode("user123");
        List<SeedProfile> profiles = List.of(
                profile("Quản trị", "admin@matching.local", Gender.OTHER, "1990-01-01", "TP.HCM", "Tài khoản quản trị", serious, "admin", adminRole, passwordEncoder.encode("admin123"), null),
                profile("Nguyễn Minh Anh", "minhanh@gmail.com", Gender.FEMALE, "2001-03-15", "TP.HCM", "Thích cà phê và đọc sách", serious, "minhanh", userRole, userPassword, "profileImage/profile1.jpg"),
                profile("Trần Quốc Bảo", "quocbao@gmail.com", Gender.MALE, "1999-08-02", "TP.HCM", "Dân IT, thích chạy bộ", serious, "quocbao", userRole, userPassword, "profileImage/profile2.jpg"),
                profile("Lê Thu Hà", "thuha@gmail.com", Gender.FEMALE, "2002-11-20", "Hà Nội", "Yêu mèo, thích nấu ăn", friends, "thuha", userRole, userPassword, "profileImage/profile3.jpg"),
                profile("Phạm Đức Long", "duclong@gmail.com", Gender.MALE, "1998-05-09", "Đà Nẵng", "Mê du lịch bụi", unsure, "duclong", userRole, userPassword, "profileImage/profile4.jpg"),
                profile("Võ Ngọc Trâm", "ngoctram@gmail.com", Gender.FEMALE, "2000-01-30", "Cần Thơ", "Thích chụp ảnh", friends, "ngoctram", userRole, userPassword, "profileImage/profile5.jpg")
        );
        userRepository.saveAll(profiles.stream().map(SeedProfile::user).toList());
        for (SeedProfile item : profiles) {
            attachDefaultPhoto(item);
        }
    }

    private void attachDefaultPhoto(SeedProfile item) {
        if (item.imagePath == null) {
            return;
        }
        ClassPathResource resource = new ClassPathResource(item.imagePath);
        byte[] bytes;
        try {
            bytes = resource.getContentAsByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Missing default profile image " + item.imagePath, ex);
        }
        String url = photoStorage.storeBytes(item.user.getId(), bytes, "image/jpeg");
        item.user.addPhoto(new Photo(url, true));
    }

    private SeedProfile profile(String name, String email, Gender g, String birth, String city, String bio,
                                RelationshipGoal goal, String username, Role role, String passwordHash,
                                String imagePath) {
        AppUser u = new AppUser();
        u.setUsername(username);
        u.setPassword(passwordHash);
        u.setRole(role);
        u.setFullName(name);
        u.setEmail(email);
        u.setGender(g);
        u.setBirthDate(LocalDate.parse(birth));
        u.setCity(city);
        u.setBio(bio);
        u.setGoal(goal);
        return new SeedProfile(u, imagePath);
    }

    private record SeedProfile(AppUser user, String imagePath) { }
}
