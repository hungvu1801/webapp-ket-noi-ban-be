package com.hutech.matching.model;
import jakarta.persistence.*;

public class AppUser_demo {
    @Entity
    @Table(name = "users")
    public class AppUser {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(name = "full_name", length = 100, nullable = false)
        private String fullName;

        @Column(nullable = false, unique = true)
        private String email;

        @ManyToOne(fetch = FetchType.LAZY)
        @JoinColumn(name = "goal_id") // khóa ngoại
        private RelationshipGoal goal;

        @Transient  // không tạo cột
        private Integer goalId;
    }

}
