package com.course.c202312010708.coursedesign.service;

import com.course.c202312010708.coursedesign.mapper.AssessmentMapper;
import com.course.c202312010708.coursedesign.mapper.CareerMapper;
import com.course.c202312010708.coursedesign.mapper.LearningTraceMapper;
import com.course.c202312010708.coursedesign.mapper.SimulationInterviewMapper;
import com.course.c202312010708.coursedesign.mapper.UserGraphPortraitAdminMapper;
import com.course.c202312010708.coursedesign.mapper.UserMapper;
import com.course.c202312010708.coursedesign.model.LearningTrace;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理端仪表盘聚合统计。各步骤独立容错，避免单表缺失导致整接口 500。
 */
@Service
public class AdminDashboardService {

    private static final Logger log = LoggerFactory.getLogger(AdminDashboardService.class);

    @Autowired
    private UserService userService;

    @Autowired
    private AssessService assessService;

    @Autowired
    private UserCareerService userCareerService;

    @Autowired
    private SimulationInterviewMapper simulationInterviewMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private AssessmentMapper assessmentMapper;

    @Autowired
    private CareerMapper careerMapper;

    @Autowired
    private LearningTraceMapper learningTraceMapper;

    @Autowired
    private UserGraphPortraitAdminMapper userGraphPortraitAdminMapper;

    private static int parseCount(Object cntObj) {
        if (cntObj == null) {
            return 0;
        }
        if (cntObj instanceof Number) {
            return ((Number) cntObj).intValue();
        }
        try {
            return Integer.parseInt(cntObj.toString().trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static LocalDate parseDay(Object dayObj) {
        if (dayObj == null) {
            return null;
        }
        if (dayObj instanceof java.sql.Timestamp) {
            return ((java.sql.Timestamp) dayObj).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        }
        if (dayObj instanceof java.util.Date) {
            return ((java.util.Date) dayObj).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        }
        if (dayObj instanceof java.sql.Date) {
            return ((java.sql.Date) dayObj).toLocalDate();
        }
        if (dayObj instanceof LocalDate) {
            return (LocalDate) dayObj;
        }
        String s = dayObj.toString();
        if (s.length() >= 10) {
            return LocalDate.parse(s.substring(0, 10));
        }
        return null;
    }

    /** MyBatis map 列名兼容：stat_day / day 及大小写差异 */
    private static LocalDate rowDay(Map<String, Object> row) {
        Object raw = firstPresent(row, "stat_day", "STAT_DAY", "day", "DAY");
        return parseDay(raw);
    }

    private static int rowCnt(Map<String, Object> row) {
        Object raw = firstPresent(row, "cnt", "CNT", "count", "COUNT");
        return parseCount(raw);
    }

    private static Object firstPresent(Map<String, Object> row, String... keys) {
        for (String k : keys) {
            if (row.containsKey(k) && row.get(k) != null) {
                return row.get(k);
            }
        }
        for (Map.Entry<String, Object> e : row.entrySet()) {
            if (e.getValue() == null) {
                continue;
            }
            String lk = e.getKey().toLowerCase();
            for (String want : keys) {
                if (lk.equalsIgnoreCase(want)) {
                    return e.getValue();
                }
            }
        }
        return null;
    }

    private static final int TREND_DAYS = 30;

    private static List<Integer> buildDailyTrend(LocalDate start, Map<LocalDate, Integer> byDay) {
        List<Integer> trend = new ArrayList<>(TREND_DAYS);
        for (int i = 0; i < TREND_DAYS; i++) {
            LocalDate d = start.plusDays(i);
            trend.add(byDay.getOrDefault(d, 0));
        }
        return trend;
    }

    public Map<String, Object> buildStats() {
        Map<String, Object> out = new LinkedHashMap<>();

        try {
            out.put("totalUsers", userService.getAllUserByPage(1, 1).getTotal());
        } catch (Exception e) {
            log.warn("admin stats: totalUsers failed: {}", e.getMessage());
            out.put("totalUsers", 0L);
        }

        try {
            out.put("totalAssessments", assessService.getAllAssessmentByPage(1, 1).getTotal());
        } catch (Exception e) {
            log.warn("admin stats: totalAssessments failed: {}", e.getMessage());
            out.put("totalAssessments", 0L);
        }

        try {
            out.put("totalMatches", userCareerService.searchUserCareer(1, 1).getTotal());
        } catch (Exception e) {
            log.warn("admin stats: totalMatches failed: {}", e.getMessage());
            out.put("totalMatches", 0L);
        }

        try {
            out.put("totalInterviews", simulationInterviewMapper.countAll());
        } catch (Exception e) {
            log.warn("admin stats: totalInterviews (simulation_interview) failed: {}", e.getMessage());
            out.put("totalInterviews", 0);
        }

        LocalDate end = LocalDate.now(ZoneId.systemDefault());
        LocalDate start = end.minusDays(TREND_DAYS - 1);
        Date from = Date.from(start.atStartOfDay(ZoneId.systemDefault()).toInstant());

        Map<LocalDate, Integer> registerByDay = new HashMap<>();
        try {
            List<Map<String, Object>> dayRows = userMapper.countNewUsersGroupedFrom(from);
            for (Map<String, Object> row : dayRows) {
                LocalDate d = rowDay(row);
                if (d == null) {
                    continue;
                }
                registerByDay.put(d, rowCnt(row));
            }
        } catch (Exception e) {
            log.warn("admin stats: newUsers trend failed: {}", e.getMessage());
        }
        List<Integer> registerTrend = buildDailyTrend(start, registerByDay);
        out.put("trendDays", TREND_DAYS);
        out.put("registerByDay", registerTrend);
        out.put("newUsersLast7Days", registerTrend);

        Map<LocalDate, Integer> assessByDay = new HashMap<>();
        try {
            List<Map<String, Object>> assessRows = assessmentMapper.countAssessmentsGroupedFrom(from);
            for (Map<String, Object> row : assessRows) {
                LocalDate d = rowDay(row);
                if (d == null) {
                    continue;
                }
                assessByDay.put(d, rowCnt(row));
            }
        } catch (Exception e) {
            log.warn("admin stats: assessments trend failed: {}", e.getMessage());
        }
        List<Integer> assessTrend = buildDailyTrend(start, assessByDay);
        out.put("assessmentByDay", assessTrend);
        out.put("assessmentsLast7Days", assessTrend);

        Map<LocalDate, Integer> matchByDay = new HashMap<>();
        try {
            List<Map<String, Object>> matchRows = careerMapper.countCareerMatchesGroupedFrom(from);
            for (Map<String, Object> row : matchRows) {
                LocalDate d = rowDay(row);
                if (d == null) {
                    continue;
                }
                matchByDay.put(d, rowCnt(row));
            }
        } catch (Exception e) {
            log.warn("admin stats: careerMatch trend failed: {}", e.getMessage());
        }
        out.put("careerMatchByDay", buildDailyTrend(start, matchByDay));

        Map<LocalDate, Integer> interviewByDay = new HashMap<>();
        try {
            List<Map<String, Object>> ivRows = simulationInterviewMapper.countInterviewsGroupedFrom(from);
            for (Map<String, Object> row : ivRows) {
                LocalDate d = rowDay(row);
                if (d == null) {
                    continue;
                }
                interviewByDay.put(d, rowCnt(row));
            }
        } catch (Exception e) {
            log.warn("admin stats: interview trend failed: {}", e.getMessage());
        }
        out.put("interviewByDay", buildDailyTrend(start, interviewByDay));

        LocalDate prevStart = start.minusDays(TREND_DAYS);
        Date prevFrom = Date.from(prevStart.atStartOfDay(ZoneId.systemDefault()).toInstant());
        long sumThisPeriod = registerTrend.stream().mapToLong(Integer::intValue).sum();
        long sumPrevPeriod = 0;
        LocalDate prevEnd = start.minusDays(1);
        try {
            List<Map<String, Object>> prevRows = userMapper.countNewUsersGroupedFrom(prevFrom);
            for (Map<String, Object> row : prevRows) {
                LocalDate d = rowDay(row);
                if (d == null) {
                    continue;
                }
                if (!d.isBefore(prevStart) && !d.isAfter(prevEnd)) {
                    sumPrevPeriod += rowCnt(row);
                }
            }
        } catch (Exception e) {
            log.warn("admin stats: prev period sum failed: {}", e.getMessage());
        }

        double growth = 0;
        if (sumPrevPeriod > 0) {
            growth = (sumThisPeriod - sumPrevPeriod) * 100.0 / sumPrevPeriod;
        } else if (sumThisPeriod > 0) {
            growth = 100;
        }
        out.put("newUserWeekOverWeekPercent", Math.round(growth * 10) / 10.0);

        try {
            out.put("assessmentByType", assessmentMapper.countAssessmentByType());
        } catch (Exception e) {
            log.warn("admin stats: assessmentByType failed: {}", e.getMessage());
            out.put("assessmentByType", Collections.emptyList());
        }

        try {
            out.put("careerDistribution", careerMapper.countCareerMatchByCareerName());
        } catch (Exception e) {
            log.warn("admin stats: careerDistribution (user_career_match) failed, try career_match_result: {}", e.getMessage());
            try {
                out.put("careerDistribution", careerMapper.countCareerMatchByTop1Job());
            } catch (Exception e2) {
                log.warn("admin stats: careerDistribution fallback failed: {}", e2.getMessage());
                out.put("careerDistribution", Collections.emptyList());
            }
        }

        try {
            out.put("topUsersByAssessment", assessmentMapper.selectTopUsersByAssessmentCount(5));
        } catch (Exception e) {
            log.warn("admin stats: topUsersByAssessment failed: {}", e.getMessage());
            out.put("topUsersByAssessment", Collections.emptyList());
        }

        return out;
    }

    public List<Map<String, Object>> recentAssessmentsForOps(Integer userId, int limit) {
        int lim = Math.max(1, Math.min(limit, 200));
        try {
            return assessmentMapper.selectRecentAssessmentsForAdmin(lim, userId);
        } catch (Exception e) {
            log.warn("recentAssessmentsForOps: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    public List<LearningTrace> learningTracesForOps(Integer userId, int limit) {
        int lim = Math.max(1, Math.min(limit, 200));
        try {
            return learningTraceMapper.selectRecentForAdmin(lim, userId);
        } catch (Exception e) {
            log.warn("learningTracesForOps: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * Node 画像表只读摘要；若当前库无该表或查询失败则返回空列表。
     */
    public List<Map<String, Object>> graphPortraitRows(int limit) {
        int lim = Math.max(1, Math.min(limit, 200));
        try {
            return userGraphPortraitAdminMapper.listActiveSummary(lim);
        } catch (Exception e) {
            log.warn("graphPortraitRows: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
}
