package com.hutech.matching.controller;

import com.hutech.matching.exception.BusinessException;
import com.hutech.matching.model.RelationshipGoal;
import com.hutech.matching.service.IGoalService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.Map;

@Controller
@RequestMapping("/goals")
public class GoalController {

    @Autowired
    private IGoalService goalService;

    @GetMapping
    public String list(Model model) {
        if (!model.containsAttribute("goal")) {
            model.addAttribute("goal", new RelationshipGoal());
        }
        loadList(model);
        return "goals/list";
    }

    @PostMapping("/add")
    public String add(@Valid @ModelAttribute("goal") RelationshipGoal goal, BindingResult bindingResult,
                      Model model, RedirectAttributes ra) {
        if (!bindingResult.hasErrors()) {
            try {
                goalService.addGoal(goal);
                ra.addFlashAttribute("success", "Đã thêm mục tiêu: " + goal.getName());
                return "redirect:/goals";
            } catch (BusinessException ex) {
                bindingResult.rejectValue("name", "business", ex.getMessage());
            }
        }
        loadList(model);
        return "goals/list";
    }

    // Trường hợp lỗi có ý nghĩa: xóa mục tiêu đang được users.goal_id tham chiếu
    @PostMapping("/delete/{id}")
    public String delete(@PathVariable Integer id, RedirectAttributes ra) {
        try {
            goalService.deleteGoal(id);
            ra.addFlashAttribute("success", "Đã xóa mục tiêu #" + id);
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/goals";
    }

    private void loadList(Model model) {
        Map<Integer, Long> counts = new LinkedHashMap<>();
        var goals = goalService.getAll();
        for (var g : goals) counts.put(g.getId(), goalService.countUsers(g.getId()));
        model.addAttribute("goals", goals);
        model.addAttribute("counts", counts);
    }
}
