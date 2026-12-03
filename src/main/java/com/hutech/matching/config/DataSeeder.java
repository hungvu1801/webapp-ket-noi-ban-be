package com.hutech.matching.config;

import com.hutech.matching.model.AppUser;
import com.hutech.matching.model.Gender;
import com.hutech.matching.model.Photo;
import com.hutech.matching.model.RelationshipGoal;
import com.hutech.matching.repository.RelationshipGoalRepository;
import com.hutech.matching.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/** Tạo dữ liệu mẫu khi bảng còn trống (chạy 1 lần lúc khởi động). */
@Component
@Profile("!test")
public class DataSeeder implements CommandLineRunner {

    private final RelationshipGoalRepository goalRepository;
    private final UserRepository userRepository;

    public DataSeeder(RelationshipGoalRepository goalRepository, UserRepository userRepository) {
        this.goalRepository = goalRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (goalRepository.count() > 0) return;

        RelationshipGoal serious = goalRepository.save(new RelationshipGoal("Mối quan hệ nghiêm túc", "Tìm người yêu lâu dài"));
        RelationshipGoal friends = goalRepository.save(new RelationshipGoal("Kết bạn mới", "Mở rộng các mối quan hệ"));
        RelationshipGoal unsure  = goalRepository.save(new RelationshipGoal("Chưa xác định", "Tìm hiểu trước rồi tính"));
        goalRepository.save(new RelationshipGoal("Bạn đồng hành du lịch", "Tìm bạn cùng đi du lịch"));

        List<AppUser> users = List.of(
                user("Nguyễn Minh Anh", "minhanh@gmail.com", Gender.FEMALE, "2001-03-15", "TP.HCM", "Thích cà phê và đọc sách", serious, 2),
                user("Trần Quốc Bảo", "quocbao@gmail.com", Gender.MALE, "1999-08-02", "TP.HCM", "Dân IT, thích chạy bộ", serious, 1),
                user("Lê Thu Hà", "thuha@gmail.com", Gender.FEMALE, "2002-11-20", "Hà Nội", "Yêu mèo, thích nấu ăn", friends, 1),
                user("Phạm Đức Long", "duclong@gmail.com", Gender.MALE, "1998-05-09", "Đà Nẵng", "Mê du lịch bụi", unsure, 3),
                user("Võ Ngọc Trâm", "ngoctram@gmail.com", Gender.FEMALE, "2000-01-30", "Cần Thơ", "Thích chụp ảnh", friends, 0)
        );
        userRepository.saveAll(users);
    }

    private AppUser user(String name, String email, Gender g, String birth, String city, String bio,
                         RelationshipGoal goal, int photoCount) {
        AppUser u = new AppUser();
        u.setFullName(name);
        u.setEmail(email);
        u.setGender(g);
        u.setBirthDate(LocalDate.parse(birth));
        u.setCity(city);
        u.setBio(bio);
        u.setGoal(goal);
        for (int i = 1; i <= photoCount; i++) {
            u.addPhoto(new Photo("/img/" + email.split("@")[0] + "-" + i + ".jpg", i == 1));
        }
        return u;
    }
}
