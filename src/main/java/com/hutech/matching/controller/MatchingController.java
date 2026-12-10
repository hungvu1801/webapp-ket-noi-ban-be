package com.hutech.matching.controller;

import com.hutech.matching.exception.ResourceNotFoundException;
import com.hutech.matching.model.AppUser;
import com.hutech.matching.service.IUserService;
import com.hutech.matching.service.MatchingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/matching")
public class MatchingController {

    @Autowired
    private MatchingService matchingService;

    @Autowired
    private IUserService userService;

    @GetMapping
    public String list(Authentication authentication, Model model) {
        model.addAttribute("adminView", isAdmin(authentication));
        try {
            AppUser me = userService.getByUsername(authentication.getName());
            model.addAttribute("cards", matchingService.cardsFor(me.getId()));
        } catch (ResourceNotFoundException ex) {
            model.addAttribute("cards", List.of());
        }
        return "matching/list";
    }

    @PostMapping("/recalculate")
    public String recalculate(RedirectAttributes ra) {
        int pairs = matchingService.recalculateAll();
        if (pairs == 0) {
            ra.addFlashAttribute("success", "Cần ít nhất hai người dùng để tính tương hợp.");
        } else {
            ra.addFlashAttribute("success", "Đã tính tương hợp cho " + pairs + " cặp.");
        }
        return "redirect:/matching";
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }
}
