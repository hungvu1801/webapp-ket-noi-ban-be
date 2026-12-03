package com.hutech.matching.service;

import com.hutech.matching.exception.BusinessException;
import com.hutech.matching.exception.ResourceNotFoundException;
import com.hutech.matching.model.RelationshipGoal;
import com.hutech.matching.repository.RelationshipGoalRepository;
import com.hutech.matching.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class GoalService implements IGoalService {

    @Autowired
    private RelationshipGoalRepository goalRepository;

    @Autowired
    private UserRepository userRepository;

    @Override
    public List<RelationshipGoal> getAll() {
        return goalRepository.findAll();
    }

    @Override
    public RelationshipGoal getGoalById(Integer id) {
        if (id == null) {
            throw new BusinessException("goalId", "Please choose goal");
        }
        // findById trả về Optional -> không tồn tại thì ném lỗi rõ ràng thay vì trả null
        return goalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Goal id can not found = " + id));
    }

    @Override
    public Map<Integer, String> toMap() {
        Map<Integer, String> m = new LinkedHashMap<>();
        for (var g : goalRepository.findAll()) m.put(g.getId(), g.getName());
        return m;
    }

    @Override
    public long countUsers(Integer goalId) {
        return userRepository.countByGoal_Id(goalId);
    }

    @Override
    @Transactional
    public RelationshipGoal addGoal(RelationshipGoal goal) {
        if (goalRepository.findByNameIgnoreCase(goal.getName().trim()).isPresent()) {
            throw new BusinessException("name", "Goal \"" + goal.getName() + "\" is existed");
        }
        goal.setName(goal.getName().trim());
        return goalRepository.save(goal);
    }

    @Override
    @Transactional
    public void deleteGoal(Integer id) {
        RelationshipGoal goal = getGoalById(id);              // 404 nếu không tồn tại
        long used = userRepository.countByGoal_Id(id);
        if (used > 0) {
            // Chặn trước khi MySQL báo lỗi khóa ngoại (FK users.goal_id)
            throw new BusinessException("Can not delete \"" + goal.getName()
                    + "\" because there are " + used + " people referenced (foreign key goal_id).");
        }
        goalRepository.deleteById(id);
    }
}
