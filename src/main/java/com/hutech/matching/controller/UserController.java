package com.hutech.matching.controller;

import com.hutech.matching.exception.BusinessException;
import com.hutech.matching.model.AppUser;
import com.hutech.matching.model.Gender;
import com.hutech.matching.service.IGoalService;
import com.hutech.matching.service.IUserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/users")
public class UserController {

    @Autowired
    private IUserService userService;

    @Autowired
    private IGoalService goalService;

    // READ + SEARCH: GET /users?keyword=...
    @GetMapping
    public String listUsers(@RequestParam(value = "keyword", required = false) String keyword, Model model) {
        model.addAttribute("users", userService.searchUsers(keyword));
        model.addAttribute("keyword", keyword);
        return "users/list";
    }

    // Xem chi tiết: GET /users/5 (id không tồn tại -> trang 404)
    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("user", userService.getUserById(id));
        model.addAttribute("backUrl", "/users");
        model.addAttribute("backLabel", "Về danh sách");
        model.addAttribute("editUrl", "/users/edit/" + id);
        model.addAttribute("profileUrl", "/users/" + id);
        model.addAttribute("primaryBase", "/users/" + id + "/photos");
        model.addAttribute("self", false);
        return "users/detail";
    }

    // CREATE - form
    @GetMapping("/add")
    public String showAddForm(Model model) {
        model.addAttribute("user", new AppUser());
        loadFormData(model);
        return "users/add";
    }

    // CREATE - xử lý
    @PostMapping("/add")
    public String addUser(@Valid @ModelAttribute("user") AppUser user, BindingResult bindingResult,
                          @RequestParam(value = "photo", required = false) MultipartFile photo,
                          Model model, RedirectAttributes ra) {
        if (bindingResult.hasErrors()) {
            loadFormData(model);
            return "users/add";
        }
        try {
            AppUser saved = userService.addUser(user);
            attachPhoto(saved.getId(), photo, ra,
                    "Đã thêm người dùng #" + saved.getId() + " - " + saved.getFullName());
        } catch (BusinessException ex) {
            rejectOnForm(bindingResult, ex);
            loadFormData(model);
            return "users/add";
        }
        return "redirect:/users";
    }

    // UPDATE - form
    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Long id, Model model) {
        AppUser user = userService.getUserById(id);
        if (user.getGoal() != null) {
            user.setGoalId(user.getGoal().getId());   // để dropdown chọn sẵn giá trị
        }
        user.setRawPassword(null);
        model.addAttribute("user", user);
        prepareEditor(model, "Sửa người dùng #" + id);
        return "users/edit";
    }

    // UPDATE - xử lý
    @PostMapping("/edit")
    public String updateUser(@Valid @ModelAttribute("user") AppUser user, BindingResult bindingResult,
                             @RequestParam(value = "photo", required = false) MultipartFile photo,
                             Model model, RedirectAttributes ra) {
        if (bindingResult.hasErrors()) {
            prepareEditor(model, "Sửa người dùng #" + user.getId());
            return "users/edit";
        }
        try {
            userService.updateUser(user);
            attachPhoto(user.getId(), photo, ra, "Đã cập nhật người dùng #" + user.getId());
        } catch (BusinessException ex) {
            rejectOnForm(bindingResult, ex);
            prepareEditor(model, "Sửa người dùng #" + user.getId());
            return "users/edit";
        }
        return "redirect:/users";
    }

    @PostMapping("/{id}/photos/{photoId}/primary")
    public String setPrimaryPhoto(@PathVariable Long id, @PathVariable Long photoId, RedirectAttributes ra) {
        userService.setPrimaryPhoto(id, photoId);
        ra.addFlashAttribute("success", "Đã đặt làm ảnh chính");
        return "redirect:/users/" + id;
    }

    // DELETE
    @PostMapping("/delete/{id}")
    public String deleteUser(@PathVariable Long id, RedirectAttributes ra) {
        userService.deleteUser(id);
        ra.addFlashAttribute("success", "Đã xóa người dùng #" + id);
        return "redirect:/users";
    }

    // BAN
    @PostMapping("/{id}/ban")
    public String banUser(@PathVariable Long id, RedirectAttributes ra) {
        try {
            userService.banUser(id);
            ra.addFlashAttribute("success", "Đã cấm người dùng #" + id);
        } catch (com.hutech.matching.exception.BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/users";
    }

    // UNBAN
    @PostMapping("/{id}/unban")
    public String unbanUser(@PathVariable Long id, RedirectAttributes ra) {
        userService.unbanUser(id);
        ra.addFlashAttribute("success", "Đã bỏ cấm người dùng #" + id);
        return "redirect:/users";
    }

    private void loadFormData(Model model) {
        model.addAttribute("goals", goalService.getAll());
        model.addAttribute("genders", Gender.values());
        model.addAttribute("editing", false);
    }

    private void prepareEditor(Model model, String pageTitle) {
        loadFormData(model);
        model.addAttribute("editing", true);
        model.addAttribute("formAction", "/users/edit");
        model.addAttribute("backUrl", "/users");
        model.addAttribute("pageTitle", pageTitle);
    }

    private void attachPhoto(Long userId, MultipartFile photo, RedirectAttributes ra, String success) {
        try {
            userService.addPhoto(userId, photo);
            ra.addFlashAttribute("success", success);
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", success + ", but no image is saved: " + ex.getMessage());
        }
    }

    private void rejectOnForm(BindingResult bindingResult, BusinessException ex) {
        if (ex.getField() != null) {
            bindingResult.rejectValue(ex.getField(), "business", ex.getMessage());
        } else {
            bindingResult.reject("business", ex.getMessage());
        }
    }
}
