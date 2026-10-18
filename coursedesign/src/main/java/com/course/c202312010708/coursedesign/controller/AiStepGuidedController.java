package com.course.c202312010708.coursedesign.controller;

import com.course.c202312010708.coursedesign.service.AiAssessmentService;
import com.course.c202312010708.coursedesign.utils.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 结构化分步引导AI测评接口
 * 用于替代开放式追问，实现"低门槛入门→逐步深化→容错兜底"的流畅体验
 */
@Slf4j
@CrossOrigin
@RestController
@RequestMapping("/aiassessment/step")
public class AiStepGuidedController {

    @Autowired
    private AiAssessmentService aiAssessmentService;

    /**
     * 获取当前步骤的结构化问题
     * 
     * @param assessmentId 测评ID
     * @param currentQuestion 当前题序（1-5）
     * @param currentStep 当前步序（1-4）
     * @param lastAnswer 上一步的用户回答（可选）
     * @param answerQuality 上一步回答的质量评估（high/medium/low，可选）
     * @return 结构化问题配置
     */
    @PostMapping("/getQuestion")
    public Result getStepQuestion(
            @RequestParam("assessment_id") Long assessmentId,
            @RequestParam("current_question") Integer currentQuestion,
            @RequestParam("current_step") Integer currentStep,
            @RequestParam(value = "last_answer", required = false) String lastAnswer,
            @RequestParam(value = "answer_quality", required = false) String answerQuality) {
        try {
            log.info("获取结构化问题，测评ID: {}, 题序: {}, 步序: {}, 回答质量: {}", 
                    assessmentId, currentQuestion, currentStep, answerQuality);
            
            return aiAssessmentService.getStepGuidedQuestion(
                    assessmentId, currentQuestion, currentStep, lastAnswer, answerQuality);
        } catch (Exception e) {
            log.error("获取结构化问题失败", e);
            return Result.error("获取问题失败: " + e.getMessage());
        }
    }

    /**
     * 提交当前步骤的答案
     * 
     * @param assessmentId 测评ID
     * @param currentQuestion 当前题序
     * @param currentStep 当前步序
     * @param selectedOptions 用户选择的选项索引（JSON数组）
     * @param supplement 用户的补充说明
     * @param answerQuality 回答质量（high/medium/low）
     * @return 提交结果和下一步问题
     */
    @PostMapping("/submitStep")
    public Result submitStepAnswer(
            @RequestParam("assessment_id") Long assessmentId,
            @RequestParam("current_question") Integer currentQuestion,
            @RequestParam("current_step") Integer currentStep,
            @RequestParam(value = "selected_options", required = false) String selectedOptions,
            @RequestParam(value = "supplement", required = false) String supplement,
            @RequestParam(value = "answer_quality", required = false) String answerQuality) {
        try {
            log.info("提交步骤答案，测评ID: {}, 题序: {}, 步序: {}, 质量: {}", 
                    assessmentId, currentQuestion, currentStep, answerQuality);
            
            return aiAssessmentService.submitStepAnswer(
                    assessmentId, currentQuestion, currentStep, 
                    selectedOptions, supplement, answerQuality);
        } catch (Exception e) {
            log.error("提交步骤答案失败", e);
            return Result.error("提交失败: " + e.getMessage());
        }
    }

    /**
     * 获取测评进度和会话状态
     * 
     * @param assessmentId 测评ID
     * @return 进度信息（当前题序、步序、百分比、已回答数等）
     */
    @GetMapping("/progress")
    public Result getProgress(@RequestParam("assessment_id") Long assessmentId) {
        try {
            log.info("获取测评进度，测评ID: {}", assessmentId);
            return aiAssessmentService.getStepProgress(assessmentId);
        } catch (Exception e) {
            log.error("获取进度失败", e);
            return Result.error("获取进度失败: " + e.getMessage());
        }
    }

    /**
     * 获取快捷示例（根据当前步骤）
     * 
     * @param assessmentId 测评ID
     * @param currentQuestion 当前题序
     * @param currentStep 当前步序
     * @return 快捷示例列表
     */
    @GetMapping("/quickExamples")
    public Result getQuickExamples(
            @RequestParam("assessment_id") Long assessmentId,
            @RequestParam("current_question") Integer currentQuestion,
            @RequestParam("current_step") Integer currentStep) {
        try {
            log.info("获取快捷示例，题序: {}, 步序: {}", currentQuestion, currentStep);
            return aiAssessmentService.getQuickExamples(currentQuestion, currentStep);
        } catch (Exception e) {
            log.error("获取快捷示例失败", e);
            return Result.error("获取示例失败: " + e.getMessage());
        }
    }
}
