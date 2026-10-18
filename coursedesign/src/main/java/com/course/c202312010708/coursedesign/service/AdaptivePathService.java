package com.course.c202312010708.coursedesign.service;

import com.course.c202312010708.coursedesign.model.PathNode;
import com.course.c202312010708.coursedesign.model.LearningPath;
import java.util.List;
import java.util.Map;

public interface AdaptivePathService {
    
    /**
     * 生成 AI 自适应学习路径
     */
    Map<String, Object> generateAdaptivePath(
        Integer userId,
        Integer careerId,
        String careerName,
        Integer professionalScore,
        Integer communicationScore,
        Integer learningScore,
        Integer pressureScore,
        Integer logicScore,
        Integer topN
    );
    
    /**
     * 根据面试反馈动态调整学习路径
     */
    Map<String, Object> adjustPathByInterviewFeedback(
        Integer userId,
        Integer careerId,
        String interviewFeedback,
        Map<String, Integer> updatedScores
    );
    
    /**
     * 根据复评反馈动态调整学习路径
     */
    Map<String, Object> adjustPathByReviewFeedback(
        Integer userId,
        Integer careerId,
        String reviewFeedback,
        Map<String, Integer> updatedScores
    );
    
    /**
     * 保存学习路径到数据库
     */
    int saveLearningPath(LearningPath learningPath);
    
    /**
     * 获取用户的学习路径历史
     */
    List<LearningPath> getUserLearningPathHistory(Integer userId, Integer careerId);
}
