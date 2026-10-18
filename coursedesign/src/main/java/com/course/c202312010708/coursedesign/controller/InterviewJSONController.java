package com.course.c202312010708.coursedesign.controller;

import com.course.c202312010708.coursedesign.model.InterviewReport;
import com.course.c202312010708.coursedesign.model.SimulationInterview;
import com.course.c202312010708.coursedesign.service.InterviewService;
import com.course.c202312010708.coursedesign.utils.Result;
import com.course.c202312010708.coursedesign.vo.InterviewVO;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@CrossOrigin
@RestController
@RequestMapping("interview")
public class InterviewJSONController {

    @Autowired
    private InterviewService interviewService;

    // 1. 创建面试+初始化问题
    @RequestMapping("createWithQuestions")
    public Result createWithQuestions(Integer userId, String interviewType) {
        try {
            SimulationInterview interview = interviewService.createInterviewWithQuestions(userId, interviewType);
            return Result.ok("面试创建成功").put("data", interview);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            return Result.error("创建面试失败");
        }
    }

    // 2. 提交问题回答
    @RequestMapping("submitAnswer")
    public Result submitAnswer(Integer interviewId, Integer questionId, String answer, Integer score) {
        try {
            boolean success = interviewService.submitQuestionAnswer(interviewId, questionId, answer, score);
            return success ? Result.ok("提交成功") : Result.error("提交失败");
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            return Result.error("提交回答失败");
        }
    }

    // 3. 生成面试报告
    @RequestMapping("generateReport")
    public Result generateReport(Integer interviewId) {
        try {
            InterviewReport report = interviewService.generateInterviewReport(interviewId);
            return Result.ok("报告生成成功").put("data", report);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            return Result.error("生成报告失败");
        }
    }

    // 4. 按用户ID查询面试列表
    @RequestMapping("listByUserId")
    public Result listByUserId(Integer userId) {
        try {
            List<InterviewVO> interviewVOList = interviewService.getInterviewsByUserId(userId);
            return Result.ok(interviewVOList);
        } catch (Exception e) {
            return Result.error("查询面试列表失败");
        }
    }

    // 5. 分页查询所有面试（管理员用）
    // 5. 分页查询所有面试（管理员用）- 修改为支持筛选
    @RequestMapping("listByPage")
    public Result listByPage(int pageNum, int pageSize,
                             @RequestParam(required = false) String interviewer,
                             @RequestParam(required = false) String status) {
        try {
            PageInfo<SimulationInterview> pageInfo = interviewService.getInterviewsByPage(pageNum, pageSize, interviewer, status);
            return Result.ok(pageInfo);
        } catch (Exception e) {
            return Result.error("分页查询面试失败");
        }
    }

    // 6. 删除面试
    @RequestMapping("delete")
    public Result deleteInterview(Integer interviewId) {
        try {
            boolean success = interviewService.deleteInterview(interviewId);
            return success ? Result.ok("删除成功") : Result.error("删除失败");
        } catch (Exception e) {
            return Result.error("删除面试失败");
        }
    }

    // 7. 获取面试详情（新增）
    @RequestMapping("getInterviewById")
    public Result getInterviewById(Integer interviewId) {
        try {
            InterviewVO interviewVO = interviewService.getInterviewById(interviewId);
            return Result.ok(interviewVO);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            return Result.error("获取面试详情失败");
        }
    }

    // 8. 更新面试信息（新增）
    @RequestMapping("updateInterview")
    public Result updateInterview(@RequestBody SimulationInterview interview) {
        try {
            boolean success = interviewService.updateInterview(interview);
            return success ? Result.ok("更新成功") : Result.error("更新失败");
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            return Result.error("更新面试失败");
        }
    }

    // 9. 批量删除面试（新增）
    @PostMapping("batchDelete")
    public Result batchDeleteInterviews(@RequestBody List<Integer> interviewIds) {
        try {
            boolean success = interviewService.batchDeleteInterviews(interviewIds);
            return success ? Result.ok("批量删除成功") : Result.error("批量删除失败");
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            return Result.error("批量删除失败");
        }
    }

    // 10. 获取所有面试类型（新增）
    @RequestMapping("getInterviewTypes")
    public Result getInterviewTypes() {
        try {
            List<String> types = Arrays.asList("技术", "HR", "产品", "运营", "设计");
            return Result.ok(types);
        } catch (Exception e) {
            return Result.error("获取面试类型失败");
        }
    }

    // 11. 根据状态统计面试数量（新增）
    @RequestMapping("getInterviewStats")
    public Result getInterviewStats() {
        try {
            Map<String, Integer> stats = interviewService.getInterviewStats();
            return Result.ok(stats);
        } catch (Exception e) {
            return Result.error("获取统计信息失败");
        }
    }

    // 12. 获取问题列表（新增）- 修复这个接口
    @RequestMapping("getQuestionsByInterviewId")
    public Result getQuestionsByInterviewId(Integer interviewId) {
        try {
            // 在 Service 中实现这个方法
            InterviewVO interviewVO = interviewService.getInterviewById(interviewId);
            return Result.ok(interviewVO.getQuestions());
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            return Result.error("获取问题列表失败");
        }
    }

    // 13. 获取报告详情（新增）- 修复这个接口
    @RequestMapping("getReportByInterviewId")
    public Result getReportByInterviewId(Integer interviewId) {
        try {
            // 在 Service 中实现这个方法
            InterviewVO interviewVO = interviewService.getInterviewById(interviewId);
            return Result.ok(interviewVO.getReport());
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            return Result.error("获取报告详情失败");
        }
    }

    // 14. 直接获取问题列表（新增）- 更简单的方式
    @RequestMapping("selectQuestionsByInterviewId")
    public Result selectQuestionsByInterviewId(Integer interviewId) {
        try {
            InterviewVO interviewVO = interviewService.getInterviewById(interviewId);
            return Result.ok(interviewVO.getQuestions());
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            return Result.error("获取问题列表失败");
        }
    }

    // 15. 直接获取报告（新增）- 更简单的方式
    @RequestMapping("selectReportByInterviewId")
    public Result selectReportByInterviewId(Integer interviewId) {
        try {
            InterviewVO interviewVO = interviewService.getInterviewById(interviewId);
            return Result.ok(interviewVO.getReport());
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            return Result.error("获取报告失败");
        }
    }
}