package com.hutech.matching.service;

import com.hutech.matching.model.RelationshipGoal;

import java.util.List;
import java.util.Map;

public interface IGoalService {
    List<RelationshipGoal> getAll();
    RelationshipGoal getGoalById(Integer id);
    Map<Integer, String> toMap();
    long countUsers(Integer goalId);
    RelationshipGoal addGoal(RelationshipGoal goal);
    void deleteGoal(Integer id);
}
