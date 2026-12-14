package com.hutech.matching.service;

import com.hutech.matching.exception.BusinessException;
import com.hutech.matching.exception.ResourceNotFoundException;
import com.hutech.matching.model.AppUser;
import com.hutech.matching.model.Photo;
import com.hutech.matching.model.RelationshipGoal;
import com.hutech.matching.model.Role;
import com.hutech.matching.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Tầng nghiệp vụ: Controller không gọi Repository trực tiếp.
 * - Chuyển goalId (transient) thành đối tượng RelationshipGoal
 * - Kiểm tra quy tắc: đủ 18 tuổi, email không trùng
 * - Kiểm soát bản ghi không tồn tại (findById -> Optional -> orElseThrow)
 */
@Service
public class UserService implements IUserService {

    public static final int MIN_AGE = 18;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private IGoalService goalService;

    @Autowired
    private PhotoStorage photoStorage;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private IRoleService roleService;

    @Autowired
    private MatchingService matchingService;

    @Autowired
    private ChatService chatService;

    @Override
    public List<AppUser> getAllUsers() {
        return userRepository.findAll();
    }

    @Override
    public List<AppUser> searchUsers(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return userRepository.findAll();
        }
        return userRepository.findByFullNameContainingIgnoreCase(keyword.trim());
    }

    @Override
    public AppUser getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Can not find User with id = " + id));
    }

    @Override
    public AppUser getByUsername(String username) {
        return userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResourceNotFoundException("Can not find User " + username));
    }

    @Override
    @Transactional
    public AppUser addUser(AppUser user) {
        checkAge(user);
        user.setUsername(requireUsername(user.getUsername()));
        if (userRepository.existsByEmailIgnoreCase(user.getEmail())) {
            throw new BusinessException("email", "Email is existed");
        }
        if (userRepository.existsByUsernameIgnoreCase(user.getUsername())) {
            throw new BusinessException("username", "Username is existed");
        }
        applyPassword(user, user.getRawPassword(), true);
        RelationshipGoal goal = goalService.getGoalById(user.getGoalId());
        user.setGoal(goal);
        user.setRole(roleService.getByName(Role.USER));
        AppUser saved = userRepository.save(user);
        matchingService.recalculateAll();
        return saved;
    }

    @Override
    @Transactional
    public AppUser updateUser(AppUser form) {
        AppUser existing = getUserById(form.getId());
        checkAge(form);
        form.setUsername(requireUsername(form.getUsername()));
        if (userRepository.existsByEmailIgnoreCaseAndIdNot(form.getEmail(), form.getId())) {
            throw new BusinessException("email", "Email is existed");
        }
        if (userRepository.existsByUsernameIgnoreCaseAndIdNot(form.getUsername(), form.getId())) {
            throw new BusinessException("username", "Username is existed");
        }
        existing.setUsername(form.getUsername());
        existing.setFullName(form.getFullName());
        existing.setEmail(form.getEmail());
        existing.setGender(form.getGender());
        existing.setBirthDate(form.getBirthDate());
        existing.setCity(form.getCity());
        existing.setBio(form.getBio());
        existing.setGoal(goalService.getGoalById(form.getGoalId()));
        applyPassword(existing, form.getRawPassword(), false);
        AppUser saved = userRepository.save(existing);
        matchingService.recalculateAll();
        return saved;
    }

    @Override
    @Transactional
    public void addPhoto(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return;
        }
        AppUser user = getUserById(userId);
        String url = photoStorage.store(userId, file);
        user.addPhoto(new Photo(url, user.getPhotos().isEmpty()));
    }

    @Override
    @Transactional
    public void setPrimaryPhoto(Long userId, Long photoId) {
        AppUser user = getUserById(userId);
        boolean found = false;
        for (Photo photo : user.getPhotos()) {
            if (photoId.equals(photo.getId())) {
                found = true;
                break;
            }
        }
        if (!found) {
            throw new ResourceNotFoundException("Can not find photo id = " + photoId);
        }
        for (Photo photo : user.getPhotos()) {
            photo.setPrimaryPhoto(photoId.equals(photo.getId()));
        }
    }

    @Override
    @Transactional
    public void deleteUser(Long id) {
        // deleteById của Spring Data 3 KHÔNG báo lỗi khi id không tồn tại -> tự kiểm tra
        if (!userRepository.existsById(id)) {
            throw new ResourceNotFoundException("Can not delete: user id = " + id + " not existed");
        }
        matchingService.removeUser(id);
        chatService.removeUser(id);
        userRepository.deleteById(id);      // cascade + orphanRemoval: xóa luôn photos
        userRepository.flush();
        matchingService.recalculateAll();
    }

    @Override
    @Transactional
    public void banUser(Long id) {
        AppUser user = getUserById(id);
        if (user.getRole() != null && Role.ADMIN.equals(user.getRole().getName())) {
            throw new BusinessException(null, "Không thể cấm tài khoản quản trị");
        }
        user.setEnabled(false);
        userRepository.save(user);
    }

    @Override
    @Transactional
    public void unbanUser(Long id) {
        AppUser user = getUserById(id);
        user.setEnabled(true);
        userRepository.save(user);
    }

    private void checkAge(AppUser user) {
        if (user.getBirthDate() != null && user.getAge() < MIN_AGE) {
            throw new BusinessException("birthDate", "User must be at least " + MIN_AGE + " or older");
        }
    }

    private String requireUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new BusinessException("username", "Username can not be blank");
        }
        return username.trim();
    }

    private void applyPassword(AppUser target, String raw, boolean required) {
        if (raw == null || raw.isBlank()) {
            if (required) {
                throw new BusinessException("rawPassword", "Password can not be blank");
            }
            return;
        }
        if (raw.length() < 6 || raw.length() > 72) {
            throw new BusinessException("rawPassword", "Password must be from 6 to 72 characters");
        }
        target.setPassword(passwordEncoder.encode(raw));
    }
}
