package com.hutech.matching.controller;

import com.hutech.matching.repository.ChatMessageRepository;
import com.hutech.matching.repository.MatchingRepository;
import com.hutech.matching.repository.RelationshipGoalRepository;
import com.hutech.matching.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/dashboard")
public class DashboardController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MatchingRepository matchingRepository;

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    @Autowired
    private RelationshipGoalRepository goalRepository;

    @GetMapping
    public String dashboard(Model model) {
        long totalUsers    = userRepository.countByRole_Name("USER");
        long bannedUsers   = userRepository.countByEnabledFalse();
        long activeUsers   = totalUsers - bannedUsers;
        long totalPairs    = matchingRepository.count();
        double avgMatch    = matchingRepository.averageMatchPercent();
        long totalMessages = chatMessageRepository.count();
        long totalGoals    = goalRepository.count();

        model.addAttribute("totalUsers",    totalUsers);
        model.addAttribute("activeUsers",   activeUsers);
        model.addAttribute("bannedUsers",   bannedUsers);
        model.addAttribute("totalPairs",    totalPairs);
        model.addAttribute("avgMatch",      Math.round(avgMatch));
        model.addAttribute("totalMessages", totalMessages);
        model.addAttribute("totalGoals",    totalGoals);
        return "dashboard";
    }
}
