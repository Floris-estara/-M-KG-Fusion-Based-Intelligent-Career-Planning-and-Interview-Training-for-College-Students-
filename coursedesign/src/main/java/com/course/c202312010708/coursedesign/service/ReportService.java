package com.course.c202312010708.coursedesign.service;

import com.course.c202312010708.coursedesign.utils.Result;

public interface ReportService {

    /**
     * 获取用户所有测评报告
     */
    Result getUserReports(Integer userId);

    /**
     * 根据报告ID获取报告详情
     */
    Result getReportDetail(Long reportId);

    /**
     * 下载报告（增加下载次数）
     */
    Result downloadReport(Long reportId);

    /**
     * 提交用户反馈
     */
    Result submitFeedback(Long reportId, Integer feedback);

    /**
     * 获取AI生成的报告解析（转换为前端需要的格式）
     */
    Result getAiReportAnalysis(Long reportId);

    /**
     * 删除测评报告
     */
    Result deleteReport(Long reportId);
}