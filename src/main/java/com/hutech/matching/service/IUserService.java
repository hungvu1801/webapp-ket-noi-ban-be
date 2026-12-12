package com.hutech.matching.service;

import com.hutech.matching.model.AppUser;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface IUserService {
    List<AppUser> getAllUsers();
    List<AppUser> searchUsers(String keyword);
    AppUser getUserById(Long id);
    AppUser getByUsername(String username);
    AppUser addUser(AppUser user);
    AppUser updateUser(AppUser user);
    void addPhoto(Long userId, MultipartFile file);
    void setPrimaryPhoto(Long userId, Long photoId);
    void deleteUser(Long id);
    void banUser(Long id);
    void unbanUser(Long id);
}
