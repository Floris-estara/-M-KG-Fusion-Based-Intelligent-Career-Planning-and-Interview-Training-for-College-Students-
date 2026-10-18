package com.course.c202312010708.coursedesign.service;

import java.util.Map;

public interface ReviewService {

    // ============== AI相关功能 ==============
    String generateWelcomeMessage(String userId, String userName);
    Map<String, Object> generateQuestion(String sessionId, Map<String, Object> previousAnswers, String dimension);
    String analyzeAnswers(String sessionId, Map<String, Object> allAnswers, String userId);
    String generateId();

    Map<String, Object> generateFriendlyAnalysis(String sessionId, Map<String, Object> allAnswers, String userId);

    // ============== 业务逻辑功能 ==============
    Map<String, Object> initReview(String userId, String userName);
    Map<String, Object> getNextQuestion(String sessionId, String userId, String dimension);
    Map<String, Object> submitAnswer(String sessionId, String questionId,
                                     String userId, String selectedOption, String customAnswer);
    Map<String, Object> completeReview(String sessionId);
    Map<String, Object> getReviewProgress(String sessionId, String userId);
}