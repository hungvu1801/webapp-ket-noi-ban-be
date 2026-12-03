package com.hutech.matching.repository;

import com.hutech.matching.model.Photo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PhotoRepository extends JpaRepository<Photo, Long> {

    // SELECT ... FROM photos WHERE user_id = ?
    List<Photo> findByUser_Id(Long userId);
}
