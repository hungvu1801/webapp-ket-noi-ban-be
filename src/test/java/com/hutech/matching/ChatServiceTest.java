package com.hutech.matching;

import com.hutech.matching.exception.BusinessException;
import com.hutech.matching.model.AppUser;
import com.hutech.matching.model.Gender;
import com.hutech.matching.model.Role;
import com.hutech.matching.model.RelationshipGoal;
import com.hutech.matching.repository.ChatMessageRepository;
import com.hutech.matching.repository.MatchingRepository;
import com.hutech.matching.repository.RelationshipGoalRepository;
import com.hutech.matching.repository.RoleRepository;
import com.hutech.matching.repository.UserRepository;
import com.hutech.matching.service.ChatLine;
import com.hutech.matching.service.ChatService;
import com.hutech.matching.service.IUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class ChatServiceTest {

    @Autowired ChatService chatService;
    @Autowired IUserService userService;
    @Autowired ChatMessageRepository messageRepository;
    @Autowired MatchingRepository matchingRepository;
    @Autowired UserRepository userRepository;
    @Autowired RoleRepository roleRepository;
    @Autowired RelationshipGoalRepository goalRepository;

    Integer goalId;

    @BeforeEach
    void setUp() {
        messageRepository.deleteAll();
        matchingRepository.deleteAll();
        userRepository.deleteAll();
        roleRepository.deleteAll();
        goalRepository.deleteAll();
        roleRepository.save(new Role(Role.USER));
        goalId = goalRepository.save(new RelationshipGoal("Kết bạn mới", "test")).getId();
    }

    private AppUser user(String username) {
        AppUser u = new AppUser();
        u.setUsername(username);
        u.setRawPassword("secret1");
        u.setFullName(username);
        u.setEmail(username + "@test.com");
        u.setGender(Gender.FEMALE);
        u.setBirthDate(LocalDate.of(2000, 1, 1));
        u.setGoalId(goalId);
        return userService.addUser(u);
    }

    @Test
    void matchedPairIsStored() {
        AppUser anha = user("anha");
        AppUser anhb = user("anhb");

        ChatLine line = chatService.send(anha.getUsername(), anhb.getId(), "  Xin chào  ");

        assertThat(line.getBody()).isEqualTo("Xin chào");
        assertThat(line.getSenderId()).isEqualTo(anha.getId());
        assertThat(line.getRecipientId()).isEqualTo(anhb.getId());
        assertThat(messageRepository.findAll()).extracting("body").containsExactly("Xin chào");
    }

    @Test
    void knownGifIsStoredAndUnknownGifIsRejected() {
        AppUser anha = user("anha");
        AppUser anhb = user("anhb");

        ChatLine line = chatService.send(anha.getUsername(), anhb.getId(), "gif:/gif/smile.gif");

        assertThat(line.isGif()).isTrue();
        assertThat(line.getGifUrl()).isEqualTo("/gif/smile.gif");
        assertThat(messageRepository.findAll()).extracting("body").containsExactly("gif:/gif/smile.gif");
        assertThatThrownBy(() -> chatService.send(anha.getUsername(), anhb.getId(), "gif:/gif/nope.gif"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("GIF không hợp lệ.");
    }

    @Test
    void rejectsSelfAdminAndUnmatched() {
        AppUser anha = user("anha");
        AppUser anhb = user("anhb");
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

        assertThatThrownBy(() -> chatService.send(anha.getUsername(), anha.getId(), "tự nhắn"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Không thể nhắn tin cho chính mình.");
        assertThatThrownBy(() -> chatService.send(anha.getUsername(), savedAdmin.getId(), "chào admin"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Tài khoản quản trị không tham gia chat.");

        matchingRepository.deleteAll();
        assertThatThrownBy(() -> chatService.send(anha.getUsername(), anhb.getId(), "chưa ghép"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Chỉ nhắn tin với người đã được ghép.");
        assertThat(messageRepository.count()).isZero();
    }
}
