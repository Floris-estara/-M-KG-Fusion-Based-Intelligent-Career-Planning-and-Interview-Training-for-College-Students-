package com.course.c202312010708.coursedesign.controller;

import lombok.extern.slf4j.Slf4j;

import com.course.c202312010708.coursedesign.model.Learn1;
import com.course.c202312010708.coursedesign.model.Resource;
import com.course.c202312010708.coursedesign.model.Skill;
import com.course.c202312010708.coursedesign.model.User;
import com.course.c202312010708.coursedesign.model.UserCareer;
import com.course.c202312010708.coursedesign.service.UserCareerService;
import com.course.c202312010708.coursedesign.service.AdaptivePathService;
import com.course.c202312010708.coursedesign.service.UserService;
import com.course.c202312010708.coursedesign.mapper.CareerSkillMapper;
import com.course.c202312010708.coursedesign.utils.Result;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@CrossOrigin
@RestController
@Slf4j
public class UserCareerController {
    @Autowired
    UserCareerService userCareerService;

    @Autowired
    AdaptivePathService adaptivePathService;

    @Autowired
    CareerSkillMapper careerSkillMapper;


    @RequestMapping("getusercareerbypage")
    public Result getusercareerbypage(
            int pageNum,
            int pageSize,
            String username,
            String careerName,
            Integer isFavorite){
        PageInfo<User> resourceList;

        if ((username != null && !username.trim().isEmpty()) ||
            (careerName != null && !careerName.trim().isEmpty()) ||
            isFavorite != null) {
            resourceList = userCareerService.searchUserCareer(pageNum, pageSize, username, careerName, isFavorite);
        } else {
            resourceList = userCareerService.searchUserCareer(pageNum, pageSize);
        }

        return Result.ok().put("data", resourceList);
    }

    @RequestMapping("deleteusercareer")
    public Result deleteusercareer(int match_id){
        log.info("删除用户职业，match_id: " + match_id);
        int result=userCareerService.deleteUserCareer(match_id);
        if(result>0){
            return Result.ok("删除成功");
        }else{
            return Result.error("删除失败");
        }
    }

    @PostMapping("updateusercareer")
    public Result updateusercareer(@RequestBody UserCareer userCareer){
        log.info("接收到更新请求: " + userCareer);
        try {
            int result = userCareerService.updateUserCareer(userCareer);
            if(result > 0){
                return Result.ok("修改成功");
            } else{
                return Result.error("修改失败");
            }
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("修改失败: " + e.getMessage());
        }
    }

    @PostMapping("addusercareer")
    public Result addusercareer(@RequestBody UserCareer userCareer){
        log.info("接收到添加请求: " + userCareer);
        try {
            int result = userCareerService.addUserCareer(userCareer);
            if(result > 0){
                return Result.ok("添加成功");
            } else{
                return Result.error("添加失败");
            }
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("添加失败: " + e.getMessage());
        }
    }

    /**
     * 收藏/取消收藏职业匹配
     * 同时更新 user_career_match.is_favorite
     * 收藏时写入 learning_path 表，取消收藏时删除
     */
    @PostMapping("updatefavorite")
    public Result updatefavorite(@RequestBody Map<String, Object> body) {
        try {
            int matchId = Integer.parseInt(body.get("match_id").toString());
            int isFavorite = Integer.parseInt(body.get("is_favorite").toString());

            // 1. 更新 user_career_match.is_favorite
            UserCareer uc = new UserCareer();
            uc.setMatch_id(matchId);
            uc.setIs_favorite(isFavorite);
            userCareerService.updateFavorite(uc);

            return Result.ok(isFavorite == 1 ? "收藏成功，已加入学习路径" : "已取消收藏");
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("操作失败: " + e.getMessage());
        }
    }

    /**
     * 获取用户收藏的职业及其学习路径（技能+资源）
     * 用于学习路径页面和首页进度展示
     */
    @GetMapping("getUserLearningPath")
    public Result getUserLearningPath(@RequestParam String username) {
        try {
            // 查询该用户收藏的所有职业匹配
            PageInfo<User> pageInfo = userCareerService.searchUserCareer(1, 100, username, null, 1);
            List<User> users = pageInfo.getList();

            List<Map<String, Object>> result = new ArrayList<>();

            for (User user : users) {
                if (user.getUserCareer() == null) continue;
                for (com.course.c202312010708.coursedesign.model.UserCareer uc : user.getUserCareer()) {
                    if (uc.getIs_favorite() != 1) continue;
                    com.course.c202312010708.coursedesign.model.Career career = uc.getCareer();
                    if (career == null) continue;

                    // 多跳：职业 → 技能 → 资源
                    List<Skill> skills = careerSkillMapper.getSkillsByCareerIdWithImportance(career.getId());
                    List<Resource> allResources = careerSkillMapper.getAllResouceSkill();

                    List<Map<String, Object>> skillNodes = new ArrayList<>();
                    for (Skill skill : skills) {
                        List<Map<String, Object>> matchedRes = new ArrayList<>();
                        for (Resource res : allResources) {
                            if (res.getSkill() != null &&
                                skill.getSkill_name() != null &&
                                skill.getSkill_name().equals(res.getSkill().getSkill_name())) {
                                Map<String, Object> resMap = new LinkedHashMap<>();
                                resMap.put("id", res.getId());
                                resMap.put("name", res.getResource_name());
                                resMap.put("type", res.getResource_type());
                                resMap.put("url", res.getResource_url());
                                resMap.put("description", res.getDescription());
                                matchedRes.add(resMap);
                            }
                        }
                        Map<String, Object> skillNode = new LinkedHashMap<>();
                        skillNode.put("skillId", skill.getId());
                        skillNode.put("skillName", skill.getSkill_name());
                        skillNode.put("category", skill.getCategory());
                        skillNode.put("description", skill.getDescription());
                        skillNode.put("proficiency", skill.getProficiency());
                        skillNode.put("resources", matchedRes);
                        skillNodes.add(skillNode);
                    }

                    Map<String, Object> pathItem = new LinkedHashMap<>();
                    pathItem.put("matchId", uc.getMatch_id());
                    pathItem.put("careerId", career.getId());
                    pathItem.put("careerName", career.getCareer_name());
                    pathItem.put("industry", career.getIndustry());
                    pathItem.put("salaryRange", career.getSalary_range());
                    pathItem.put("demandTrend", career.getDemand_trend());
                    pathItem.put("matchScore", uc.getMatch_score());
                    pathItem.put("skillCount", skills.size());
                    pathItem.put("skills", skillNodes);
                    result.add(pathItem);
                }
            }

            return Result.ok().put("data", result);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("获取学习路径失败: " + e.getMessage());
        }
    }

    /**
     * AI 自适应学习路径生成接口
     */
    @GetMapping("adaptivePath")
    public Result adaptivePath(
            @RequestParam Integer userId,
            @RequestParam Integer careerId,
            @RequestParam(required = false) String careerName,
            @RequestParam(defaultValue = "70") Integer professionalScore,
            @RequestParam(defaultValue = "70") Integer communicationScore,
            @RequestParam(defaultValue = "70") Integer learningScore,
            @RequestParam(defaultValue = "70") Integer pressureScore,
            @RequestParam(defaultValue = "70") Integer logicScore,
            @RequestParam(defaultValue = "15") Integer topN) {
        try {
            // 如果职业ID查不到技能，尝试用职业名称查询
            Map<String, Object> pathData = adaptivePathService.generateAdaptivePath(
                userId, careerId, careerName, professionalScore, communicationScore, learningScore,
                pressureScore, logicScore, topN
            );
            return Result.ok().put("data", pathData);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("生成学习路径失败: " + e.getMessage());
        }
    }

    /**
     * 根据学习路径节点生成具体的学习任务
     */
    @GetMapping("generateLearningTasks")
    public Result generateLearningTasks(
            @RequestParam Integer userId,
            @RequestParam Integer pathId,
            @RequestParam Integer skillId) {
        try {
            Map<String, Object> tasks = new HashMap<>();
            
            // 1. 获取技能信息
            Skill skill = careerSkillMapper.getSkillById(skillId);
            if (skill == null) {
                return Result.error("技能不存在");
            }
            
            // 2. 获取该技能的所有资源
            List<Resource> resources = careerSkillMapper.getAllResouceSkill().stream()
                .filter(res -> res.getSkill() != null && 
                        skill.getSkill_name() != null &&
                        skill.getSkill_name().equals(res.getSkill().getSkill_name()))
                .collect(Collectors.toList());
            
            // 3. 生成学习任务
            List<Map<String, Object>> taskList = new ArrayList<>();
            
            // 任务1：理论学习
            if (!resources.isEmpty()) {
                Map<String, Object> task1 = new LinkedHashMap<>();
                task1.put("taskId", "theory_" + skillId);
                task1.put("taskName", "【理论学习】" + skill.getSkill_name() + "基础");
                task1.put("description", "学习" + skill.getSkill_name() + "的核心概念和理论");
                task1.put("duration", "3-5小时");
                task1.put("resources", resources.stream()
                    .filter(r -> r.getResource_type() != null && 
                            (r.getResource_type().contains("视频") || r.getResource_type().contains("文章")))
                    .limit(3)
                    .collect(Collectors.toList()));
                task1.put("status", "未开始");
                task1.put("priority", "高");
                taskList.add(task1);
            }
            
            // 任务2：实践项目
            Map<String, Object> task2 = new LinkedHashMap<>();
            task2.put("taskId", "practice_" + skillId);
            task2.put("taskName", "【实践项目】" + skill.getSkill_name() + "应用");
            task2.put("description", "通过实际项目应用" + skill.getSkill_name() + "，巩固所学知识");
            task2.put("duration", "5-10小时");
            task2.put("resources", resources.stream()
                .filter(r -> r.getResource_type() != null && r.getResource_type().contains("项目"))
                .limit(2)
                .collect(Collectors.toList()));
            task2.put("status", "未开始");
            task2.put("priority", "高");
            taskList.add(task2);
            
            // 任务3：深度学习
            Map<String, Object> task3 = new LinkedHashMap<>();
            task3.put("taskId", "advanced_" + skillId);
            task3.put("taskName", "【深度学习】" + skill.getSkill_name() + "进阶");
            task3.put("description", "学习" + skill.getSkill_name() + "的高级特性和最佳实践");
            task3.put("duration", "3-5小时");
            task3.put("resources", resources.stream()
                .filter(r -> r.getResource_type() != null && r.getResource_type().contains("文档"))
                .limit(2)
                .collect(Collectors.toList()));
            task3.put("status", "未开始");
            task3.put("priority", "中");
            taskList.add(task3);
            
            // 任务4：知识检验
            Map<String, Object> task4 = new LinkedHashMap<>();
            task4.put("taskId", "test_" + skillId);
            task4.put("taskName", "【知识检验】" + skill.getSkill_name() + "测试");
            task4.put("description", "通过测试验证" + skill.getSkill_name() + "的掌握程度");
            task4.put("duration", "1-2小时");
            task4.put("resources", new ArrayList<>());
            task4.put("status", "未开始");
            task4.put("priority", "中");
            taskList.add(task4);
            
            tasks.put("skillName", skill.getSkill_name());
            tasks.put("skillDescription", skill.getDescription());
            tasks.put("totalTasks", taskList.size());
            tasks.put("estimatedTotalHours", "12-22小时");
            tasks.put("tasks", taskList);
            
            return Result.ok("已生成学习任务").put("data", tasks);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("生成学习任务失败: " + e.getMessage());
        }
    }

    /**
     * 根据复评反馈动态调整学习路径
     */
    @PostMapping("adjustPathByReview")
    public Result adjustPathByReview(
            @RequestParam Integer userId,
            @RequestParam Integer careerId,
            @RequestBody Map<String, Object> body) {
        try {
            String reviewFeedback = (String) body.get("reviewFeedback");
            @SuppressWarnings("unchecked")
            Map<String, Integer> updatedScores = (Map<String, Integer>) body.get("updatedScores");
            
            Map<String, Object> pathData = adaptivePathService.adjustPathByReviewFeedback(
                userId, careerId, reviewFeedback, updatedScores
            );
            return Result.ok("已根据复评反馈调整学习路径").put("data", pathData);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("调整学习路径失败: " + e.getMessage());
        }
    }

}
