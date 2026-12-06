package com.hutech.matching.repository;

import com.hutech.matching.model.AppUser;
import com.hutech.matching.model.Gender;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserRepository extends JpaRepository<AppUser, Long> {

    // Query Method: SELECT ... FROM users WHERE upper(full_name) LIKE upper('%keyword%')
    List<AppUser> findByFullNameContainingIgnoreCase(String keyword);

    // Lọc theo khóa ngoại: WHERE goal_id = ? AND gender = ?
    List<AppUser> findByGoal_IdAndGender(Integer goalId, Gender gender);

    // Đếm số người dùng đang tham chiếu tới 1 mục tiêu
    long countByGoal_Id(Integer goalId);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

//    AppUser findByUsername(String username) {
//        return ;
//    }
}
