package com.hutech.matching.controller;

import com.hutech.matching.exception.BusinessException;
import com.hutech.matching.model.AppUser;
import com.hutech.matching.model.Gender;
import com.hutech.matching.service.IGoalService;
import com.hutech.matching.service.IUserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    @Autowired
    private IUserService userService;

    @Autowired
    private IGoalService goalService;

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String showRegister(Model model) {
        model.addAttribute("user", new AppUser());
        loadFormData(model);
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("user") AppUser user, BindingResult bindingResult,
                           @RequestParam(value = "photo", required = false) MultipartFile photo,
                           Model model) {
        if (bindingResult.hasErrors()) {
            loadFormData(model);
            return "register";
        }
        try {
            AppUser saved = userService.addUser(user);
            try {
                userService.addPhoto(saved.getId(), photo);
            } catch (BusinessException ignored) {
                // The account exists; the photo can be added after login.
            }
        } catch (BusinessException ex) {
            if (ex.getField() != null) {
                bindingResult.rejectValue(ex.getField(), "business", ex.getMessage());
            } else {
                bindingResult.reject("business", ex.getMessage());
            }
            loadFormData(model);
            return "register";
        }
        return "redirect:/login?registered";
    }

    @GetMapping("/access-denied")
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String denied(Model model) {
        model.addAttribute("status", 403);
        model.addAttribute("message", "Bạn không có quyền truy cập trang này.");
        return "error";
    }

    private void loadFormData(Model model) {
        model.addAttribute("goals", goalService.getAll());
        model.addAttribute("genders", Gender.values());
        model.addAttribute("editing", false);
    }
}
