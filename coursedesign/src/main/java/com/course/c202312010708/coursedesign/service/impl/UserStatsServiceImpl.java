package com.course.c202312010708.coursedesign.service.impl;

import com.course.c202312010708.coursedesign.model.*;
import com.course.c202312010708.coursedesign.service.InterviewService;
import com.course.c202312010708.coursedesign.service.PlanService;
import com.course.c202312010708.coursedesign.service.UserCareerService;
import com.course.c202312010708.coursedesign.service.UserStatsService;
import com.course.c202312010708.coursedesign.vo.InterviewVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class UserStatsServiceImpl implements UserStatsService {

    @Autowired
    private InterviewService interviewService;
    @Autowired
    private PlanService planService;
    @Autowired
    private UserCareerService userCareerService;
    @Autowired
    private com.course.c202312010708.coursedesign.service.UserService userService;

    @Override
    public Map<String, Object> getDashboardStats(Integer userId) {
        Map<String, Object> result = new HashMap<>();
        if (userId == null) {
            result.put("error", "用户ID不能为空");
            return result;
        }

        User user = userService.getUserById(userId);
        if (user == null) {
            result.put("error", "用户不存在");
            return result;
        }

        // 1. 面试统计
        Map<String, Object> interviewStats = buildInterviewStats(userId);
        result.put("interviewStats", interviewStats);

        // 2. 学习统计
        Map<String, Object> learnStats = buildLearnStats(userId);
        result.put("learnStats", learnStats);

        // 3. 职业匹配统计
        Map<String, Object> careerStats = buildCareerStats(user);
        result.put("careerStats", careerStats);

        // 4. 技能雷达图数据（从面试报告、职业匹配等综合）
        List<Map<String, Object>> skillRadar = buildSkillRadar(userId, user);
        result.put("skillRadar", skillRadar);

        return result;
    }

    private Map<String, Object> buildInterviewStats(Integer userId) {
        Map<String, Object> stats = new HashMap<>();
        List<InterviewVO> list = interviewService.getInterviewsByUserId(userId);
        stats.put("totalCount", list.size());

        // 按类型统计
        Map<String, Long> typeCount = list.stream()
                .filter(vo -> vo.getInterview() != null && vo.getInterview().getInterviewType() != null)
                .collect(Collectors.groupingBy(
                        vo -> vo.getInterview().getInterviewType(),
                        Collectors.counting()
                ));
        stats.put("typeDistribution", typeCount);

        // 成绩趋势（有报告的面试，按时间排序）
        List<Map<String, Object>> scoreTrend = new ArrayList<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MM-dd");
        list.stream()
                .filter(vo -> vo.getReport() != null && vo.getReport().getTotalScore() != null)
                .sorted((a, b) -> {
                    var da = a.getInterview() != null ? a.getInterview().getCreateTime() : null;
                    var db = b.getInterview() != null ? b.getInterview().getCreateTime() : null;
                    if (da == null) return 1;
                    if (db == null) return -1;
                    return da.compareTo(db);
                })
                .limit(10)
                .forEach(vo -> {
                    Map<String, Object> point = new HashMap<>();
                    if (vo.getInterview() != null && vo.getInterview().getCreateTime() != null) {
                        point.put("date", vo.getInterview().getCreateTime().format(fmt));
                    } else {
                        point.put("date", "");
                    }
                    point.put("score", vo.getReport().getTotalScore());
                    point.put("type", vo.getInterview() != null ? vo.getInterview().getInterviewType() : "");
                    scoreTrend.add(point);
                });
        stats.put("scoreTrend", scoreTrend);

        // 平均分
        double avgScore = list.stream()
                .filter(vo -> vo.getReport() != null && vo.getReport().getTotalScore() != null)
                .mapToInt(vo -> vo.getReport().getTotalScore())
                .average()
                .orElse(0);
        stats.put("avgScore", Math.round(avgScore * 10) / 10.0);

        return stats;
    }

    private Map<String, Object> buildLearnStats(Integer userId) {
        Map<String, Object> stats = new HashMap<>();
        List<LearnPlan> plans = planService.getPlansByUserId(userId);
        stats.put("totalCount", plans.size());

        int completed = (int) plans.stream().filter(p -> p.getStatus() != null && p.getStatus() == 2).count();
        int inProgress = (int) plans.stream().filter(p -> p.getStatus() != null && p.getStatus() == 1).count();
        stats.put("completedCount", completed);
        stats.put("inProgressCount", inProgress);

        double avgProgress = plans.stream()
                .filter(p -> p.getProgress() != null)
                .mapToInt(LearnPlan::getProgress)
                .average()
                .orElse(0);
        stats.put("avgProgress", Math.round(avgProgress));

        // 各计划进度（用于柱状图）
        List<Map<String, Object>> planProgress = plans.stream()
                .limit(8)
                .map(p -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("name", p.getPlan_name() != null ? p.getPlan_name() : "未命名");
                    m.put("progress", p.getProgress() != null ? p.getProgress() : 0);
                    m.put("status", p.getStatus() != null ? p.getStatus() : 0);
                    return m;
                })
                .collect(Collectors.toList());
        stats.put("planProgress", planProgress);

        return stats;
    }

    private Map<String, Object> buildCareerStats(User user) {
        Map<String, Object> stats = new HashMap<>();
        if (user == null || user.getUsername() == null) {
            stats.put("matchCount", 0);
            stats.put("topCareers", Collections.emptyList());
            stats.put("skillGapCount", 0);
            return stats;
        }
        var page = userCareerService.searchUserCareer(1, 50, user.getUsername(), null, null);
        List<User> users = page.getList();
        int matchCount = 0;
        List<String> topCareers = new ArrayList<>();
        int skillGapCount = 0;

        for (User u : users) {
            if (u.getUser_id() != user.getUser_id()) continue;
            if (u.getUserCareer() != null) {
                matchCount = u.getUserCareer().size();
                for (UserCareer uc : u.getUserCareer()) {
                    if (uc.getCareer() != null && uc.getCareer().getCareer_name() != null) {
                        topCareers.add(uc.getCareer().getCareer_name());
                    }
                    if (uc.getSkillGap() != null) {
                        skillGapCount += uc.getSkillGap().size();
                    }
                }
                break;
            }
        }
        stats.put("matchCount", matchCount);
        stats.put("topCareers", topCareers.stream().limit(5).collect(Collectors.toList()));
        stats.put("skillGapCount", skillGapCount);
        return stats;
    }

    private List<Map<String, Object>> buildSkillRadar(Integer userId, User user) {
        // 默认技能维度（可从测评报告解析，这里用通用维度）
        String[] dimensions = {"技术能力", "沟通表达", "逻辑思维", "专业知识", "学习能力", "职业规划"};
        int[] values = {60, 65, 70, 55, 75, 60}; // 默认值

        // 尝试从面试报告中提取各维度得分
        List<InterviewVO> interviews = interviewService.getInterviewsByUserId(userId);
        int count = 0;
        int techSum = 0, commSum = 0, logicSum = 0, profSum = 0, learnSum = 0, careerSum = 0;
        for (InterviewVO vo : interviews) {
            if (vo.getReport() == null) continue;
            InterviewReport r = vo.getReport();
            if (r.getTechnicalScore() != null) { techSum += r.getTechnicalScore(); count++; }
            if (r.getCommunicationScore() != null) { commSum += r.getCommunicationScore(); count++; }
            if (r.getLogicalScore() != null) { logicSum += r.getLogicalScore(); count++; }
            if (r.getProfessionalScore() != null) { profSum += r.getProfessionalScore(); count++; }
        }
        if (count > 0) {
            int n = interviews.size();
            values[0] = techSum > 0 ? Math.min(100, techSum / n) : values[0];
            values[1] = commSum > 0 ? Math.min(100, commSum / n) : values[1];
            values[2] = logicSum > 0 ? Math.min(100, logicSum / n) : values[2];
            values[3] = profSum > 0 ? Math.min(100, profSum / n) : values[3];
        }

        List<Map<String, Object>> radar = new ArrayList<>();
        for (int i = 0; i < dimensions.length; i++) {
            Map<String, Object> item = new HashMap<>();
            item.put("dimension", dimensions[i]);
            item.put("value", values[i]);
            radar.add(item);
        }
        return radar;
    }
}
