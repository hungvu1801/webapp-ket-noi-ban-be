package com.hutech.matching.service;

import com.hutech.matching.model.AppUser;

import java.util.List;

public interface IUserService {
    List<AppUser> getAllUsers();
    List<AppUser> searchUsers(String keyword);
    AppUser getUserById(Long id);
    AppUser addUser(AppUser user);
    AppUser updateUser(AppUser user);
    void deleteUser(Long id);
}
