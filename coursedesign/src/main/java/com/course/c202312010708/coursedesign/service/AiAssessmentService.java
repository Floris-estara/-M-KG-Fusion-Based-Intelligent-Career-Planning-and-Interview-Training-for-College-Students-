package com.course.c202312010708.coursedesign.service;


import com.course.c202312010708.coursedesign.utils.Result;

/**
 * AI测评服务接口
 */
public interface AiAssessmentService {

    /**
     * 初始化AI测评
     * @param userId 用户ID
     * @param ipAddress IP地址
     * @param deviceType 设备类型
     * @param quickResult 快速测评结果JSON（可选）
     * @return Result对象
     */
    Result initAiAssessment(Integer userId, String ipAddress, String deviceType, String quickResult);

    /**
     * 提交AI测评答案
     * @param assessmentId 测评ID
     * @param userAnswer 用户答案
     * @return Result对象
     */
    Result submitAnswer(Long assessmentId, String userAnswer);

    /**
     * 生成AI测评报告
     * @param assessmentId 测评ID
     * @return Result对象
     */
    Result generateReport(Long assessmentId);

    /**
     * 获取当前测评会话状态（8维得分、进度、弱项、COMET层次）
     * @param assessmentId 测评ID
     * @return Result对象
     */
    Result getSessionState(Long assessmentId);

    /**
     * 获取用户AI测评历史
     * @param userId 用户ID
     * @return Result对象
     */
    Result getAiAssessmentHistory(Integer userId);

    /**
     * 获取结构化分步引导问题
     * @param assessmentId 测评ID
     * @param currentQuestion 当前题序
     * @param currentStep 当前步序
     * @param lastAnswer 上一步答案
     * @param answerQuality 回答质量
     * @return Result对象
     */
    Result getStepGuidedQuestion(Long assessmentId, Integer currentQuestion, Integer currentStep, 
                                 String lastAnswer, String answerQuality);

    /**
     * 提交分步引导答案
     * @param assessmentId 测评ID
     * @param currentQuestion 当前题序
     * @param currentStep 当前步序
     * @param selectedOptions 选择的选项
     * @param supplement 补充说明
     * @param answerQuality 回答质量
     * @return Result对象
     */
    Result submitStepAnswer(Long assessmentId, Integer currentQuestion, Integer currentStep,
                           String selectedOptions, String supplement, String answerQuality);

    /**
     * 获取分步测评进度
     * @param assessmentId 测评ID
     * @return Result对象
     */
    Result getStepProgress(Long assessmentId);

    /**
     * 获取快捷示例
     * @param currentQuestion 当前题序
     * @param currentStep 当前步序
     * @return Result对象
     */
    Result getQuickExamples(Integer currentQuestion, Integer currentStep);
}