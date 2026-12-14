package com.hutech.matching;

import com.hutech.matching.service.NoOpPhotoStorage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAccessTest {

    @Autowired
    MockMvc mvc;

    @Test
    void anonymousVisitorIsSentToLogin() throws Exception {
        mvc.perform(get("/users"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(username = "minhanh", roles = "USER")
    void userCannotOpenAdminPages() throws Exception {
        mvc.perform(get("/users")).andExpect(status().isForbidden());
        mvc.perform(get("/goals")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminCanOpenUsersAndGoals() throws Exception {
        mvc.perform(get("/users")).andExpect(status().isOk());
        mvc.perform(get("/goals")).andExpect(status().isOk());
    }

    @Test
    void anonymousVisitorCannotOpenChat() throws Exception {
        mvc.perform(get("/chat"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void anonymousVisitorCannotOpenMatching() throws Exception {
        mvc.perform(get("/matching"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(username = "minhanh", roles = "USER")
    void userCanReadMatchingButCannotRecalculate() throws Exception {
        mvc.perform(get("/matching")).andExpect(status().isOk());
        mvc.perform(post("/matching/recalculate").with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    void anonymousVisitorCannotOpenPhotos() throws Exception {
        mvc.perform(get("/media/users/3/abc.jpg"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(username = "minhanh", roles = "USER")
    void userCanLoadAProfilePhoto() throws Exception {
        mvc.perform(get("/media/users/3/abc.jpg"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes(NoOpPhotoStorage.TEST_BYTES));
    }

    @Test
    @WithMockUser(username = "minhanh", roles = "USER")
    void userCannotLoadARejectedPhotoKey() throws Exception {
        mvc.perform(get("/media/users/3/photo.gif")).andExpect(status().isNotFound());
        mvc.perform(get("/media/users/abc/a.jpg")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminCanRecalculateMatching() throws Exception {
        mvc.perform(post("/matching/recalculate").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/matching"));
    }
}
