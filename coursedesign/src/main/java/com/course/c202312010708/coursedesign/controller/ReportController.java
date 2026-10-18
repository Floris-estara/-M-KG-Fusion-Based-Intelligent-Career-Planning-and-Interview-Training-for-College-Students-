package com.course.c202312010708.coursedesign.controller;

import com.course.c202312010708.coursedesign.service.ReportService;
import com.course.c202312010708.coursedesign.utils.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Slf4j
@CrossOrigin
@RestController
@RequestMapping("/report")
public class ReportController {

    @Autowired
    private ReportService reportService;

    /**
     * 获取用户所有报告
     */
    @GetMapping("/user")
    public Result getUserReports(@RequestParam("user_id") Integer userId) {
        log.info("获取用户报告列表，用户ID: {}", userId);
        return reportService.getUserReports(userId);
    }

    /**
     * 获取报告详情
     */
    @GetMapping("/detail")
    public Result getReportDetail(@RequestParam("report_id") Long reportId) {
        log.info("获取报告详情，报告ID: {}", reportId);
        return reportService.getReportDetail(reportId);
    }

    /**
     * 下载报告
     */
    @PostMapping("/download")
    public Result downloadReport(@RequestParam("report_id") Long reportId) {
        log.info("下载报告，报告ID: {}", reportId);
        return reportService.downloadReport(reportId);
    }

    /**
     * 提交反馈
     */
    @PostMapping("/feedback")
    public Result submitFeedback(@RequestParam("report_id") Long reportId,
                                 @RequestParam("feedback") Integer feedback) {
        log.info("提交反馈，报告ID: {}, 反馈: {}", reportId, feedback);
        return reportService.submitFeedback(reportId, feedback);
    }

    /**
     * 删除报告
     */
    @DeleteMapping("/delete")
    public Result deleteReport(@RequestParam("report_id") Long reportId) {
        log.info("删除报告，报告ID: {}", reportId);
        return reportService.deleteReport(reportId);
    }
}