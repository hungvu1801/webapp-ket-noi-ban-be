package com.hutech.matching.repository;

import com.hutech.matching.model.AppUser;
import com.hutech.matching.model.Gender;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserRepository_demo
        extends JpaRepository<AppUser, Long> {
    // Query method: Spring sinh SQL từ tên hàm
    List<AppUser>
    findByFullNameContainingIgnoreCase(String kw);
    List<AppUser>
    findByGoal_IdAndGender(Integer id, Gender g);
    long countByGoal_Id(Integer goalId);
}
