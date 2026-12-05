package com.hutech.matching;

import com.hutech.matching.exception.BusinessException;
import com.hutech.matching.exception.ResourceNotFoundException;
import com.hutech.matching.model.AppUser;
import com.hutech.matching.model.Gender;
import com.hutech.matching.model.Photo;
import com.hutech.matching.model.RelationshipGoal;
import com.hutech.matching.repository.PhotoRepository;
import com.hutech.matching.repository.RelationshipGoalRepository;
import com.hutech.matching.repository.UserRepository;
import com.hutech.matching.service.IGoalService;
import com.hutech.matching.service.IUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class UserServiceTest {

    @Autowired IUserService userService;
    @Autowired IGoalService goalService;
    @Autowired UserRepository userRepository;
    @Autowired PhotoRepository photoRepository;
    @Autowired RelationshipGoalRepository goalRepository;

    Integer goalId;

    @BeforeEach
    void setUp() {
        photoRepository.deleteAll();
        userRepository.deleteAll();
        goalRepository.deleteAll();
        goalId = goalRepository.save(new RelationshipGoal("Kết bạn mới", "test")).getId();
    }

    private AppUser newUser(String email, LocalDate birth) {
        AppUser u = new AppUser();
        u.setFullName("Nguyễn Văn Test");
        u.setEmail(email);
        u.setGender(Gender.MALE);
        u.setBirthDate(birth);
        u.setGoalId(goalId);
        return u;
    }

    @Test
    void create_read_update_delete_success() {
        // CREATE
        AppUser saved = userService.addUser(newUser("a@test.com", LocalDate.of(2000, 1, 1)));
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getGoal().getId()).isEqualTo(goalId);          // khóa ngoại goal_id đã được gán

        // READ + query method
        assertThat(userService.getUserById(saved.getId()).getEmail()).isEqualTo("a@test.com");
        assertThat(userRepository.findByFullNameContainingIgnoreCase("văn test")).hasSize(1);

        // UPDATE
        AppUser form = newUser("a@test.com", LocalDate.of(2000, 1, 1));
        form.setId(saved.getId());
        form.setCity("TP.HCM");
        userService.updateUser(form);
        assertThat(userService.getUserById(saved.getId()).getCity()).isEqualTo("TP.HCM");

        // DELETE
        userService.deleteUser(saved.getId());
        assertThat(userRepository.existsById(saved.getId())).isFalse();
    }

    @Test
    void getUserById_notFound_throws404Exception() {
        assertThatThrownBy(() -> userService.getUserById(9999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("9999");
    }

    @Test
    void deleteUser_notFound_throws404Exception() {
        assertThatThrownBy(() -> userService.deleteUser(9999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void addUser_under18_isRejected() {
        AppUser kid = newUser("kid@test.com", LocalDate.now().minusYears(16));
        assertThatThrownBy(() -> userService.addUser(kid))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("18");
        assertThat(userRepository.count()).isZero();
    }

    @Test
    void addUser_duplicateEmail_isRejected() {
        userService.addUser(newUser("dup@test.com", LocalDate.of(1999, 5, 5)));
        assertThatThrownBy(() -> userService.addUser(newUser("DUP@test.com", LocalDate.of(1998, 5, 5))))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void deleteGoal_inUse_isRejected() {
        userService.addUser(newUser("b@test.com", LocalDate.of(2001, 2, 2)));
        assertThatThrownBy(() -> goalService.deleteGoal(goalId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("foreign key");
        assertThat(goalRepository.existsById(goalId)).isTrue();
    }

    @Test
    void setPrimaryPhoto_switchesFlag() {
        AppUser u = newUser("primary@test.com", LocalDate.of(2001, 2, 2));
        u.addPhoto(new Photo("/img/a.jpg", true));
        u.addPhoto(new Photo("/img/b.jpg", false));
        AppUser saved = userService.addUser(u);
        Long secondId = saved.getPhotos().get(1).getId();

        userService.setPrimaryPhoto(saved.getId(), secondId);

        assertThat(photoRepository.findByUser_Id(saved.getId()))
                .filteredOn(Photo::isPrimaryPhoto)
                .extracting(Photo::getId)
                .containsExactly(secondId);
    }

    @Test
    void setPrimaryPhoto_photoOfAnotherUser_throws() {
        AppUser owner = newUser("owner@test.com", LocalDate.of(2000, 1, 1));
        owner.addPhoto(new Photo("/img/owner.jpg", true));
        AppUser savedOwner = userService.addUser(owner);
        AppUser other = userService.addUser(newUser("other@test.com", LocalDate.of(1999, 1, 1)));

        assertThatThrownBy(() -> userService.setPrimaryPhoto(other.getId(), savedOwner.getPhotos().get(0).getId()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteUser_cascadesPhotos() {
        AppUser u = newUser("c@test.com", LocalDate.of(2001, 2, 2));
        u.addPhoto(new Photo("/img/c-1.jpg", true));
        AppUser saved = userService.addUser(u);
        assertThat(photoRepository.findByUser_Id(saved.getId())).hasSize(1);

        userService.deleteUser(saved.getId());
        assertThat(photoRepository.count()).isZero();
    }
}
