package com.hutech.matching.model;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Quyền đăng nhập. 1 role - N người dùng (khóa ngoại users.role_id).
 */
@Entity
@Table(name = "roles")
public class Role {

    public static final String USER = "USER";
    public static final String ADMIN = "ADMIN";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "name", length = 20, nullable = false, unique = true)
    private String name;

    @OneToMany(mappedBy = "role")
    private List<AppUser> users = new ArrayList<>();

    public Role() { }

    public Role(String name) {
        this.name = name;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public List<AppUser> getUsers() { return users; }
    public void setUsers(List<AppUser> users) { this.users = users; }
}
