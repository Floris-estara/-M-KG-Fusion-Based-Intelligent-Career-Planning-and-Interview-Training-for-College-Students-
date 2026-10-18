package com.course.c202312010708.coursedesign.service.impl;

import com.course.c202312010708.coursedesign.mapper.AssessmentReportMapper;
import com.course.c202312010708.coursedesign.model.AssessmentReport;
import com.course.c202312010708.coursedesign.service.ReportService;
import com.course.c202312010708.coursedesign.utils.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class ReportServiceImpl implements ReportService {

    @Autowired
    private AssessmentReportMapper assessmentReportMapper;

    @Override
    public Result getUserReports(Integer userId) {
        try {
            log.info("获取用户报告列表，用户ID: {}", userId);

            List<AssessmentReport> reports = assessmentReportMapper.getByUserId(userId);

            // 简单转换，不用解析JSON
            List<Map<String, Object>> reportList = new ArrayList<>();
            for (AssessmentReport report : reports) {
                Map<String, Object> item = new HashMap<>();
                item.put("report_id", report.getReport_id());
                item.put("assessment_id", report.getAssessment_id());
                item.put("report_title", report.getReport_title());
                item.put("report_generate_time", report.getReport_generate_time());
                item.put("download_count", report.getDownload_count());
                item.put("user_feedback", report.getUser_feedback());

                // 直接存JSON字符串，让前端自己解析
                item.put("has_personality", report.getPersonality_score() != null);
                item.put("has_interest", report.getInterest_score() != null);
                item.put("has_skill", report.getSkill_score() != null);

                reportList.add(item);
            }

            return Result.ok().put("reports", reportList).put("total", reportList.size());

        } catch (Exception e) {
            log.error("获取用户报告失败，用户ID: {}", userId, e);
            return Result.error("获取报告列表失败");
        }
    }

    @Override
    public Result getReportDetail(Long reportId) {
        try {
            log.info("获取报告详情，报告ID: {}", reportId);

            AssessmentReport report = assessmentReportMapper.getById(reportId);
            if (report == null) {
                return Result.error("报告不存在");
            }

            // 最简单的方式：直接返回整个对象
            // MyBatis会把JSON字段作为String返回，前端自己处理
            return Result.ok(report);

        } catch (Exception e) {
            log.error("获取报告详情失败，报告ID: {}", reportId, e);
            return Result.error("获取报告详情失败");
        }
    }

    @Override
    public Result getAiReportAnalysis(Long reportId) {
        try {
            log.info("获取AI报告分析，报告ID: {}", reportId);

            AssessmentReport report = assessmentReportMapper.getById(reportId);
            if (report == null) {
                return Result.error("报告不存在");
            }

            // 构建简单的结果，不解析JSON
            Map<String, Object> result = new HashMap<>();
            result.put("report_id", report.getReport_id());
            result.put("title", report.getReport_title());
            result.put("generate_time", report.getReport_generate_time());

            // 直接返回原始字符串，让前端解析
            result.put("personality_score", report.getPersonality_score());
            result.put("interest_score", report.getInterest_score());
            result.put("skill_score", report.getSkill_score());
            result.put("ai_interpretation", report.getAi_interpretation());
            result.put("values_summary", report.getValues_summary());
            result.put("career_recommendation", report.getCareer_recommendation());

            // 如果AI解读太长，提供摘要
            if (report.getAi_interpretation() != null) {
                String aiContent = report.getAi_interpretation();
                if (aiContent.length() > 200) {
                    result.put("summary", aiContent.substring(0, 200) + "...");
                } else {
                    result.put("summary", aiContent);
                }
            }

            return Result.ok(result);

        } catch (Exception e) {
            log.error("获取AI报告分析失败，报告ID: {}", reportId, e);
            return Result.error("获取分析失败");
        }
    }

    // 其他方法保持原样...
    @Override
    public Result downloadReport(Long reportId) {
        try {
            log.info("下载报告，报告ID: {}", reportId);

            int result = assessmentReportMapper.incrementDownloadCount(reportId);
            if (result > 0) {
                return Result.ok("下载成功");
            } else {
                return Result.error("报告不存在");
            }

        } catch (Exception e) {
            log.error("下载报告失败，报告ID: {}", reportId, e);
            return Result.error("下载失败");
        }
    }

    @Override
    public Result submitFeedback(Long reportId, Integer feedback) {
        try {
            log.info("提交反馈，报告ID: {}, 反馈: {}", reportId, feedback);

            if (feedback != 0 && feedback != 1) {
                return Result.error("反馈值必须是0或1");
            }

            int result = assessmentReportMapper.updateUserFeedback(reportId, feedback);
            if (result > 0) {
                return Result.ok("反馈提交成功");
            } else {
                return Result.error("报告不存在");
            }

        } catch (Exception e) {
            log.error("提交反馈失败，报告ID: {}", reportId, e);
            return Result.error("提交反馈失败");
        }
    }

    @Override
    public Result deleteReport(Long reportId) {
        try {
            log.info("删除报告，报告ID: {}", reportId);

            int result = assessmentReportMapper.deleteAssessmentReport(reportId);
            if (result > 0) {
                return Result.ok("删除成功");
            } else {
                return Result.error("报告不存在");
            }

        } catch (Exception e) {
            log.error("删除报告失败，报告ID: {}", reportId, e);
            return Result.error("删除失败");
        }
    }
}