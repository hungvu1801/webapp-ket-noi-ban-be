package com.hutech.matching.repository;

import com.hutech.matching.model.RelationshipGoal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

// Không cần @Repository, Spring Data JPA tự phát hiện và tạo bean lúc runtime
public interface RelationshipGoalRepository extends JpaRepository<RelationshipGoal, Integer> {

    // SELECT ... FROM relationship_goals WHERE upper(name) = upper(?)
    Optional<RelationshipGoal> findByNameIgnoreCase(String name);
}
