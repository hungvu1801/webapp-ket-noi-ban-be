package com.hutech.matching.controller;

import com.hutech.matching.exception.BusinessException;
import com.hutech.matching.model.AppUser;
import com.hutech.matching.model.Gender;
import com.hutech.matching.service.IGoalService;
import com.hutech.matching.service.IUserService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/account")
public class AccountController {

    @Autowired
    private IUserService userService;

    @Autowired
    private IGoalService goalService;

    @GetMapping
    public String detail(Authentication authentication, Model model) {
        AppUser user = current(authentication);
        model.addAttribute("user", user);
        model.addAttribute("editUrl", "/account/edit");
        model.addAttribute("profileUrl", "/account");
        model.addAttribute("primaryBase", "/account/photos");
        model.addAttribute("self", true);
        return "users/detail";
    }

    @GetMapping("/edit")
    public String showEdit(Authentication authentication, Model model) {
        AppUser user = current(authentication);
        if (user.getGoal() != null) {
            user.setGoalId(user.getGoal().getId());
        }
        user.setRawPassword(null);
        model.addAttribute("user", user);
        prepareEditor(model);
        return "users/edit";
    }

    @PostMapping("/edit")
    public String update(Authentication authentication,
                         @Valid @ModelAttribute("user") AppUser form, BindingResult bindingResult,
                         @RequestParam(value = "photo", required = false) MultipartFile photo,
                         Model model, RedirectAttributes ra) {
        form.setId(current(authentication).getId());
        if (bindingResult.hasErrors()) {
            prepareEditor(model);
            return "users/edit";
        }
        try {
            userService.updateUser(form);
            try {
                userService.addPhoto(form.getId(), photo);
                ra.addFlashAttribute("success", "Đã cập nhật hồ sơ");
            } catch (BusinessException photoEx) {
                ra.addFlashAttribute("error", "Đã cập nhật hồ sơ, nhưng không lưu được ảnh: " + photoEx.getMessage());
            }
        } catch (BusinessException ex) {
            if (ex.getField() != null) {
                bindingResult.rejectValue(ex.getField(), "business", ex.getMessage());
            } else {
                bindingResult.reject("business", ex.getMessage());
            }
            prepareEditor(model);
            return "users/edit";
        }
        return "redirect:/account";
    }

    @PostMapping("/photos/{photoId}/primary")
    public String setPrimary(Authentication authentication, @PathVariable Long photoId, RedirectAttributes ra) {
        userService.setPrimaryPhoto(current(authentication).getId(), photoId);
        ra.addFlashAttribute("success", "Đã đặt ảnh #" + photoId + " làm ảnh chính");
        return "redirect:/account";
    }

    @PostMapping("/delete")
    public String delete(Authentication authentication, HttpServletRequest request) throws ServletException {
        userService.deleteUser(current(authentication).getId());
        request.logout();
        return "redirect:/login?logout";
    }

    private AppUser current(Authentication authentication) {
        return userService.getByUsername(authentication.getName());
    }

    private void prepareEditor(Model model) {
        model.addAttribute("goals", goalService.getAll());
        model.addAttribute("genders", Gender.values());
        model.addAttribute("editing", true);
        model.addAttribute("formAction", "/account/edit");
        model.addAttribute("backUrl", "/account");
        model.addAttribute("pageTitle", "Sửa hồ sơ");
    }
}
