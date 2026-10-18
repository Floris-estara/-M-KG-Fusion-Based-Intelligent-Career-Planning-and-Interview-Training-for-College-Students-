package com.course.c202312010708.coursedesign.controller;

import com.course.c202312010708.coursedesign.model.LearnPlan;
import com.course.c202312010708.coursedesign.model.Skill;
import com.course.c202312010708.coursedesign.model.UserAssessment;
import com.course.c202312010708.coursedesign.mapper.CareerSkillMapper;
import com.course.c202312010708.coursedesign.mapper.LearnPlanMapper;
import com.course.c202312010708.coursedesign.service.AdaptiveLearnPathService;
import com.course.c202312010708.coursedesign.service.AssessService;
import com.course.c202312010708.coursedesign.service.PlanService;
import com.course.c202312010708.coursedesign.utils.Result;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@CrossOrigin // 解决跨域问题（前后端分离必备）
@RestController
public class LearnJSONController {
    @Autowired
    PlanService  planService;
    @Autowired
    AdaptiveLearnPathService adaptiveLearnPathService;
    @Autowired
    LearnPlanMapper learnPlanMapper;
    @Autowired
    CareerSkillMapper careerSkillMapper;
    //查询所有结果
    @RequestMapping("getalluserplan")
    public Result getalluserplan(){

        List<LearnPlan> result=planService.getAllUserPlan();
        return Result.ok().put("data",result);
    }

    @RequestMapping("deleteuserplan")
    public Result deleteuserplan(int id){
        //todo 登录校验
        int result=planService.deleteUserPlan(id);
        if(result>0){
            return Result.ok("删除成功");
        }
        return Result.error("删除失败");
    }




    @RequestMapping("adduserplan")
    public Result adduserplan(
            int user_id,
            int career_id,
            String plan_name,
            int progress,
            int status,
            String start_time, // 接收字符串类型
            String end_time) { // 接收字符串类型

        try {
            // 手动解析时间格式
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            Date startDate = sdf.parse(start_time);
            Date endDate = sdf.parse(end_time);

            // 构造实体类
            LearnPlan plan = new LearnPlan();
            plan.setUser_id(user_id);
            plan.setCareer_id(career_id);
            plan.setPlan_name(plan_name);
            plan.setProgress(progress);
            plan.setStatus(status);
            plan.setStart_time(startDate);
            plan.setEnd_time(endDate);
            plan.setCreated_at(new Date()); // 手动设置创建时间
            plan.setUpdated_at(new Date()); // 手动设置更新时间

            int result = planService.addUserPlan(plan);
            return result > 0 ? Result.ok("添加成功") : Result.error("添加失败");
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("添加失败：时间格式错误");
        }
    }

    @RequestMapping("getplanbyuserid")
    public Result getplanbyuserid(Integer userId){
        List<LearnPlan> result = planService.getPlansByUserId(userId);
        return Result.ok().put("data", result);
    }

    @RequestMapping("updateuserplan")
    public Result updateuserplan(LearnPlan learnPlan){
        int result=planService.updateUserPlan(learnPlan);
        if(result>0){
            return Result.ok("更新成功");
        }else{
            return Result.error("更新失败");
        }
    }

    /**
     * 更新学习任务状态，并同步学习计划进度（供 Task.vue / 移动端调用）
     */
    @org.springframework.web.bind.annotation.PostMapping("updatetaskstatus")
    public Result updatetaskstatus(@org.springframework.web.bind.annotation.RequestBody Map<String, Object> requestData){
        try {
            Integer taskId = requestData.get("task_id") == null ? null : Integer.valueOf(String.valueOf(requestData.get("task_id")));
            Integer planId = requestData.get("plan_id") == null ? null : Integer.valueOf(String.valueOf(requestData.get("plan_id")));
            Integer status = requestData.get("status") == null ? null : Integer.valueOf(String.valueOf(requestData.get("status")));
            String lastLearnTime = requestData.get("last_learn_time") == null ? null : String.valueOf(requestData.get("last_learn_time"));
            String actualCompleteTime = requestData.get("actual_complete_time") == null ? null : String.valueOf(requestData.get("actual_complete_time"));
            String learnDuration = requestData.get("learn_duration") == null ? null : String.valueOf(requestData.get("learn_duration"));
            String notes = requestData.get("notes") == null ? null : String.valueOf(requestData.get("notes"));

            if (taskId == null || planId == null || status == null) {
                return Result.error("参数缺失：task_id、plan_id、status不能为空");
            }

            int row = learnPlanMapper.updateTaskStatus(taskId, planId, status, lastLearnTime, actualCompleteTime, learnDuration, notes);
            if (row <= 0) {
                return Result.error("任务状态更新失败");
            }
            learnPlanMapper.refreshPlanProgressByPlanId(planId);
            return Result.ok("任务状态更新成功");
        } catch (Exception e) {
            return Result.error("任务状态更新异常: " + e.getMessage());
        }
    }

    // =====================================================================
    // 创新点2：自适应生长式学习路径接口
    // =====================================================================

    /**
     * 按职业名称生成自适应路径（前端传top1Job字符串）
     */
    @org.springframework.web.bind.annotation.GetMapping("adaptivePathByName")
    public Result adaptivePathByName(
            @org.springframework.web.bind.annotation.RequestParam Integer userId,
            @org.springframework.web.bind.annotation.RequestParam String careerName,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "70") Double professionalScore,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "70") Double communicationScore,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "70") Double learningScore,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "70") Double pressureScore,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "70") Double logicScore,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "10") Integer topN
    ) {
        try {
            double[] dimScores = {professionalScore, communicationScore, learningScore, pressureScore, logicScore};
            java.util.List<java.util.Map<String, Object>> path =
                    adaptiveLearnPathService.generateAdaptivePathByCareerName(userId, careerName, dimScores, topN);
            java.util.Map<String, Object> resp = new java.util.LinkedHashMap<>();
            resp.put("userId", userId);
            resp.put("careerName", careerName);
            resp.put("pathNodes", path);
            resp.put("nodeCount", path.size());
            resp.put("algorithm", "多跳推理+短板检测+注意力权重+RL奖励函数");
            return Result.ok("路径生成成功").put("data", resp);
        } catch (Exception e) {
            return Result.error("路径生成失败：" + e.getMessage());
        }
    }

    /**
     * 生成个性化自适应学习路径
     * 多跳推理：职业→技能→资源 + 短板检测 + 注意力权重 + RL奖励评分
     */
    @org.springframework.web.bind.annotation.PostMapping("adaptivePath")
    public Result adaptivePath(
            @org.springframework.web.bind.annotation.RequestParam Integer userId,
            @org.springframework.web.bind.annotation.RequestParam Integer careerId,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "70") Double professionalScore,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "70") Double communicationScore,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "70") Double learningScore,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "70") Double pressureScore,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "70") Double logicScore,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "10") Integer topN
    ) {
        try {
            double[] dimScores = {professionalScore, communicationScore, learningScore, pressureScore, logicScore};
            java.util.List<java.util.Map<String, Object>> path =
                    adaptiveLearnPathService.generateAdaptivePath(userId, careerId, dimScores, topN);
            java.util.Map<String, Object> resp = new java.util.LinkedHashMap<>();
            resp.put("userId", userId);
            resp.put("careerId", careerId);
            resp.put("pathNodes", path);
            resp.put("nodeCount", path.size());
            resp.put("algorithm", "多跳推理+短板检测+注意力权重+RL奖励函数");
            return Result.ok("路径生成成功").put("data", resp);
        } catch (Exception e) {
            return Result.error("路径生成失败：" + e.getMessage());
        }
    }

    /**
     * 获取RL奖励评分（用于路径质量评估）
     */
    @org.springframework.web.bind.annotation.GetMapping("rlReward")
    public Result rlReward(
            @org.springframework.web.bind.annotation.RequestParam Integer userId,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "70") Double p,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "70") Double c,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "70") Double l,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "70") Double pr,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "70") Double lo
    ) {
        try {
            double[] scores = {p, c, l, pr, lo};
            double reward = adaptiveLearnPathService.calcRLReward(userId, scores);
            java.util.List<LearnPlan> plans = adaptiveLearnPathService.getUserLearnProgress(userId);
            int avgProgress = plans.stream()
                    .mapToInt(plan -> plan.getProgress() != null ? plan.getProgress() : 0)
                    .sum();
            int totalPlans = plans.size();
            java.util.Map<String, Object> resp = new java.util.LinkedHashMap<>();
            resp.put("userId", userId);
            resp.put("rlRewardScore", reward);
            resp.put("totalPlans", totalPlans);
            resp.put("totalProgress", avgProgress);
            resp.put("rewardFormula", "完成率×0.3 + 测评提升×0.5 + 交互频次×0.2");
            return Result.ok().put("data", resp);
        } catch (Exception e) {
            return Result.error("获取奖励评分失败：" + e.getMessage());
        }
    }

    @RequestMapping("planlistbyname")
    public Result planlistbynam(String name){
        List<LearnPlan> planList=planService.searchPlanByUserName(name);
        return Result.ok().put("data", planList);
    }

    @RequestMapping("planlistbypage")
    public Result planlistbypage(int pageNum, int pageSize){
        PageInfo<LearnPlan> planList=planService.getAllPlanByPage(pageNum,pageSize);
        return Result.ok().put("data", planList);
    }

    /**
     * 复评/模拟面试后自动调参：向学习计划回写“补强任务”。
     * 请求体示例：
     * {
     *   "userId": 1,
     *   "source": "review|interview",
     *   "weakDimensions": ["沟通表达","逻辑思维"],
     *   "planId": 12
     * }
     */
    @org.springframework.web.bind.annotation.PostMapping("api/learning/auto-tune-plan")
    public Result autoTunePlan(@org.springframework.web.bind.annotation.RequestBody Map<String, Object> body) {
        try {
            Integer userId = body.get("userId") == null ? null : Integer.valueOf(String.valueOf(body.get("userId")));
            Integer planId = body.get("planId") == null ? null : Integer.valueOf(String.valueOf(body.get("planId")));
            String source = body.get("source") == null ? "unknown" : String.valueOf(body.get("source"));
            List<String> weakDimensions = toStringList(body.get("weakDimensions"));

            if (userId == null || userId <= 0) {
                return Result.error("userId不能为空");
            }

            LearnPlan targetPlan = resolveTargetPlan(userId, planId);
            if (targetPlan == null || targetPlan.getId() == null) {
                return Result.error("未找到可调参的学习计划");
            }

            int finalPlanId = targetPlan.getId();
            int skillId = resolveSkillId(targetPlan.getCareer_id());
            int nextWeek = (learnPlanMapper.findMaxScheduledWeekByPlanId(finalPlanId) == null ? 0 : learnPlanMapper.findMaxScheduledWeekByPlanId(finalPlanId)) + 1;
            int scheduledMonth = Math.max(1, (nextWeek - 1) / 4 + 1);

            List<String> taskNames = buildTuneTasks(weakDimensions, source);
            int inserted = 0;
            for (String taskName : taskNames) {
                Integer exists = learnPlanMapper.countLearningPlanDetailByTaskName(finalPlanId, taskName);
                if (exists != null && exists > 0) {
                    continue;
                }
                int rows = learnPlanMapper.insertAutoTuneLearningTask(
                        finalPlanId,
                        "动态调参补强",
                        taskName,
                        3,
                        skillId,
                        0,
                        "2",
                        scheduledMonth,
                        nextWeek,
                        0,
                        8,
                        "来源=" + source + "；弱项=" + String.join("、", weakDimensions)
                );
                if (rows > 0) {
                    inserted++;
                    nextWeek++;
                    scheduledMonth = Math.max(1, (nextWeek - 1) / 4 + 1);
                }
            }

            learnPlanMapper.refreshPlanProgressByPlanId(finalPlanId);
            return Result.ok("调参完成").put("data", Map.of(
                    "planId", finalPlanId,
                    "insertedTasks", inserted,
                    "source", source,
                    "weakDimensions", weakDimensions
            ));
        } catch (Exception e) {
            return Result.error("自动调参失败: " + e.getMessage());
        }
    }

    private LearnPlan resolveTargetPlan(Integer userId, Integer planId) {
        List<LearnPlan> plans = planService.getPlansByUserId(userId);
        if (plans == null || plans.isEmpty()) {
            return null;
        }
        if (planId != null && planId > 0) {
            for (LearnPlan p : plans) {
                if (p.getId() != null && p.getId().equals(planId)) {
                    return p;
                }
            }
        }
        for (LearnPlan p : plans) {
            if (p.getStatus() == null || p.getStatus() != 2) {
                return p;
            }
        }
        return plans.get(0);
    }

    private int resolveSkillId(Integer careerId) {
        if (careerId != null && careerId > 0) {
            List<Skill> skills = careerSkillMapper.getSkillsByCareerIdWithImportance(careerId);
            if (skills != null && !skills.isEmpty() && skills.get(0).getId() > 0) {
                return skills.get(0).getId();
            }
        }
        List<Skill> all = careerSkillMapper.getAllSkills();
        if (all != null && !all.isEmpty() && all.get(0).getId() > 0) {
            return all.get(0).getId();
        }
        return 1;
    }

    private List<String> buildTuneTasks(List<String> weakDimensions, String source) {
        Set<String> result = new LinkedHashSet<>();
        String merged = String.join(" ", weakDimensions).toLowerCase();

        if (merged.contains("沟通") || merged.contains("表达")) {
            result.add("结构化表达训练：STAR法回答3道行为问题");
        }
        if (merged.contains("逻辑")) {
            result.add("逻辑强化训练：完成2道系统设计拆解并复盘");
        }
        if (merged.contains("抗压") || merged.contains("压力")) {
            result.add("高压场景模拟：限时完成1次追问面试演练");
        }
        if (merged.contains("学习") || merged.contains("迁移")) {
            result.add("学习迁移训练：将1个新知识点应用到现有项目");
        }
        if (result.isEmpty()) {
            if ("interview".equalsIgnoreCase(source)) {
                result.add("面试复盘任务：根据本次报告补齐2项薄弱能力");
            } else {
                result.add("复评改进任务：围绕本周期弱项完成1次专项训练");
            }
        }
        return new ArrayList<>(result);
    }

    @SuppressWarnings("unchecked")
    private List<String> toStringList(Object raw) {
        if (!(raw instanceof List)) {
            return new ArrayList<>();
        }
        List<Object> src = (List<Object>) raw;
        List<String> out = new ArrayList<>();
        for (Object item : src) {
            if (item != null) {
                String s = String.valueOf(item).trim();
                if (!s.isEmpty()) {
                    out.add(s);
                }
            }
        }
        return out;
    }

}
