package com.hutech.matching.service;

import com.hutech.matching.exception.BusinessException;
import com.hutech.matching.exception.ResourceNotFoundException;
import com.hutech.matching.model.AppUser;
import com.hutech.matching.model.Photo;
import com.hutech.matching.model.RelationshipGoal;
import com.hutech.matching.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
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
    @Transactional
    public AppUser addUser(AppUser user) {
        checkAge(user);
        if (userRepository.existsByEmailIgnoreCase(user.getEmail())) {
            throw new BusinessException("email", "Email is existed");
        }
        RelationshipGoal goal = goalService.getGoalById(user.getGoalId());
        user.setGoal(goal);                 // JPA lấy goal.id ghi vào cột khóa ngoại goal_id
        return userRepository.save(user);   // id == null -> INSERT
    }

    @Override
    @Transactional
    public AppUser updateUser(AppUser form) {
        AppUser existing = getUserById(form.getId());   // 404 nếu id không tồn tại
        checkAge(form);
        if (userRepository.existsByEmailIgnoreCaseAndIdNot(form.getEmail(), form.getId())) {
            throw new BusinessException("email", "Email is existed");
        }
        // Chép dữ liệu form vào entity đang được quản lý (giữ nguyên createdAt, photos)
        existing.setFullName(form.getFullName());
        existing.setEmail(form.getEmail());
        existing.setGender(form.getGender());
        existing.setBirthDate(form.getBirthDate());
        existing.setCity(form.getCity());
        existing.setBio(form.getBio());
        existing.setGoal(goalService.getGoalById(form.getGoalId()));
        return userRepository.save(existing);           // id != null -> UPDATE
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
        userRepository.deleteById(id);      // cascade + orphanRemoval: xóa luôn photos
    }

    private void checkAge(AppUser user) {
        if (user.getBirthDate() != null && user.getAge() < MIN_AGE) {
            throw new BusinessException("birthDate", "User must be at least " + MIN_AGE + " or older");
        }
    }
}
