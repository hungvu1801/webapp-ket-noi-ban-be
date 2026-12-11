package com.hutech.matching;

import com.hutech.matching.exception.BusinessException;
import com.hutech.matching.exception.ResourceNotFoundException;
import com.hutech.matching.model.AppUser;
import com.hutech.matching.model.Gender;
import com.hutech.matching.model.Photo;
import com.hutech.matching.model.RelationshipGoal;
import com.hutech.matching.model.Role;
import com.hutech.matching.repository.ChatMessageRepository;
import com.hutech.matching.repository.MatchingRepository;
import com.hutech.matching.repository.PhotoRepository;
import com.hutech.matching.repository.RelationshipGoalRepository;
import com.hutech.matching.repository.RoleRepository;
import com.hutech.matching.repository.UserRepository;
import com.hutech.matching.service.IGoalService;
import com.hutech.matching.service.IRoleService;
import com.hutech.matching.service.IUserService;
import com.hutech.matching.service.MatchRow;
import com.hutech.matching.service.MatchingService;
import com.hutech.matching.service.SwipeCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class UserServiceTest {

    @Autowired IUserService userService;
    @Autowired IGoalService goalService;
    @Autowired IRoleService roleService;
    @Autowired UserRepository userRepository;
    @Autowired PhotoRepository photoRepository;
    @Autowired MatchingRepository matchingRepository;
    @Autowired ChatMessageRepository chatMessageRepository;
    @Autowired MatchingService matchingService;
    @Autowired RelationshipGoalRepository goalRepository;
    @Autowired RoleRepository roleRepository;

    Integer goalId;
    Integer userRoleId;

    @BeforeEach
    void setUp() {
        chatMessageRepository.deleteAll();
        matchingRepository.deleteAll();
        photoRepository.deleteAll();
        userRepository.deleteAll();
        roleRepository.deleteAll();
        goalRepository.deleteAll();
        userRoleId = roleRepository.save(new Role(Role.USER)).getId();
        goalId = goalRepository.save(new RelationshipGoal("Kết bạn mới", "test")).getId();
    }

    private AppUser newUser(String email, LocalDate birth) {
        AppUser u = new AppUser();
        u.setUsername(email.substring(0, email.indexOf('@')));
        u.setRawPassword("secret1");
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
        assertThat(saved.getGoal().getId()).isEqualTo(goalId);
        assertThat(saved.getRole().getName()).isEqualTo(Role.USER);
        assertThat(saved.getPassword()).isNotEqualTo("secret1");
        String passwordHash = saved.getPassword();

        // READ + query method
        assertThat(userService.getUserById(saved.getId()).getEmail()).isEqualTo("a@test.com");
        assertThat(userRepository.findByFullNameContainingIgnoreCase("văn test")).hasSize(1);

        // UPDATE
        AppUser form = newUser("a@test.com", LocalDate.of(2000, 1, 1));
        form.setId(saved.getId());
        form.setCity("TP.HCM");
        form.setRawPassword(null);
        userService.updateUser(form);
        AppUser updated = userService.getUserById(saved.getId());
        assertThat(updated.getCity()).isEqualTo("TP.HCM");
        assertThat(updated.getPassword()).isEqualTo(passwordHash);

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
        u.addPhoto(new Photo("/profileImage/a.jpg", true));
        u.addPhoto(new Photo("/profileImage/b.jpg", false));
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
        owner.addPhoto(new Photo("/profileImage/owner.jpg", true));
        AppUser savedOwner = userService.addUser(owner);
        AppUser other = userService.addUser(newUser("other@test.com", LocalDate.of(1999, 1, 1)));

        assertThatThrownBy(() -> userService.setPrimaryPhoto(other.getId(), savedOwner.getPhotos().get(0).getId()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void addUser_duplicateUsername_isRejected() {
        userService.addUser(newUser("one@test.com", LocalDate.of(1999, 5, 5)));
        AppUser second = newUser("two@test.com", LocalDate.of(1998, 5, 5));
        second.setUsername("ONE");
        assertThatThrownBy(() -> userService.addUser(second))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void deleteRole_inUse_isRejected() {
        userService.addUser(newUser("role@test.com", LocalDate.of(2001, 2, 2)));
        assertThatThrownBy(() -> roleService.deleteRole(userRoleId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("foreign key");
        assertThat(roleRepository.existsById(userRoleId)).isTrue();
    }

    @Test
    void deleteUser_cascadesPhotos() {
        AppUser u = newUser("c@test.com", LocalDate.of(2001, 2, 2));
        u.addPhoto(new Photo("/profileImage/c-1.jpg", true));
        AppUser saved = userService.addUser(u);
        assertThat(photoRepository.findByUser_Id(saved.getId())).hasSize(1);

        userService.deleteUser(saved.getId());
        assertThat(photoRepository.count()).isZero();
        assertThat(matchingRepository.count()).isZero();
    }

    @Test
    void matching_sameGoalAndBio_isComplete_andDropsWhenUserIsDeleted() {
        AppUser first = newUser("anha@test.com", LocalDate.of(2000, 1, 1));
        first.setFullName("Người A");
        first.setBio("Thích cà phê và đọc sách");
        AppUser second = newUser("anhb@test.com", LocalDate.of(2000, 2, 2));
        second.setFullName("Người B");
        second.setBio("Thích cà phê và đọc sách");
        AppUser third = newUser("anhc@test.com", LocalDate.of(2000, 3, 3));
        third.setFullName("Người C");
        third.setBio("Mê bóng đá và xe hơi");

        AppUser savedA = userService.addUser(first);
        userService.addUser(second);
        AppUser savedC = userService.addUser(third);

        List<MatchRow> rows = matchingService.allRows();
        assertThat(rows).hasSize(3);
        assertThat(rows).allSatisfy(row -> assertThat(row.getUser1Id()).isLessThan(row.getUser2Id()));
        MatchRow identical = rows.stream()
                .filter(row -> (row.getUser1Name().equals("Người A") && row.getUser2Name().equals("Người B"))
                        || (row.getUser1Name().equals("Người B") && row.getUser2Name().equals("Người A")))
                .findFirst()
                .orElseThrow();
        assertThat(identical.getPercent()).isEqualTo(100.0);
        assertThat(matchingService.rowsFor(savedA.getId()))
                .extracting(MatchRow::getOtherName)
                .containsExactlyInAnyOrder("Người B", "Người C");
        assertThat(matchingService.cardsFor(savedA.getId()))
                .extracting(SwipeCard::getName)
                .containsExactly("Người B", "Người C");
        assertThat(matchingService.cardsFor(savedA.getId()).get(0).getBio())
                .isEqualTo("Thích cà phê và đọc sách");

        userService.deleteUser(savedC.getId());
        assertThat(matchingRepository.count()).isEqualTo(1);
        assertThat(matchingService.rowsFor(savedA.getId())).hasSize(1);
    }

    @Test
    void matching_skipsAdmin() {
        userService.addUser(newUser("left@test.com", LocalDate.of(2000, 1, 1)));
        userService.addUser(newUser("right@test.com", LocalDate.of(2000, 2, 2)));
        Role adminRole = roleRepository.save(new Role(Role.ADMIN));
        AppUser admin = new AppUser();
        admin.setUsername("admin");
        admin.setPassword("hash");
        admin.setRole(adminRole);
        admin.setFullName("Quản trị");
        admin.setEmail("admin@matching.local");
        admin.setGender(Gender.OTHER);
        admin.setBirthDate(LocalDate.of(1990, 1, 1));
        admin.setGoal(goalRepository.findById(goalId).orElseThrow());
        AppUser savedAdmin = userRepository.save(admin);

        matchingService.recalculateAll();

        assertThat(matchingRepository.count()).isEqualTo(1);
        assertThat(matchingService.allRows())
                .allSatisfy(row -> {
                    assertThat(row.getUser1Name()).isNotEqualTo("Quản trị");
                    assertThat(row.getUser2Name()).isNotEqualTo("Quản trị");
                });
        assertThat(matchingService.rowsFor(savedAdmin.getId())).isEmpty();
    }
}
