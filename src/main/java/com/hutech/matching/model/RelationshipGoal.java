package com.hutech.matching.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

/**
 * Mục tiêu kết nối (vai trò giống Category trong giáo trình).
 * 1 mục tiêu - N người dùng.
 */
@Entity
@Table(name = "relationship_goals")
public class RelationshipGoal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @NotBlank(message = "Relationship goal name can not be blanked.")
    @Size(min = 2, max = 50, message = "Relationship goal must be from 2 to 50 characters.")
    @Column(name = "name", length = 50, nullable = false, unique = true)
    private String name;

    @Size(max = 255)
    @Column(name = "description")
    private String description;

    // Phía "một" của quan hệ: mappedBy trỏ tới trường goal bên AppUser.
    // Không cascade xóa: không cho xóa mục tiêu khi còn người dùng tham chiếu.
    @OneToMany(mappedBy = "goal")
    private List<AppUser> users = new ArrayList<>();

    public RelationshipGoal() { }

    public RelationshipGoal(String name, String description) {
        this.name = name;
        this.description = description;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public List<AppUser> getUsers() { return users; }
    public void setUsers(List<AppUser> users) { this.users = users; }
}
