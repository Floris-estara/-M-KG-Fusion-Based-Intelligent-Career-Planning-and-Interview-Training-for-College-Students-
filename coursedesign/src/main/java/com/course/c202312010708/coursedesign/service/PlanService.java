package com.course.c202312010708.coursedesign.service;

import com.course.c202312010708.coursedesign.model.LearnPlan;
import com.course.c202312010708.coursedesign.model.UserAssessment;
import com.github.pagehelper.PageInfo;

import java.util.List;

public interface PlanService {
    // 新增
    public int addUserPlan(LearnPlan learnPlan);

    //删除
    public int deleteUserPlan(int id);

    // 更新
    public int updateUserPlan(LearnPlan learnPlan);

    // 查询
    public List<LearnPlan> getAllUserPlan();

    //分页
    public PageInfo<LearnPlan> getAllPlanByPage(int pageNum, int pageSize);
    //根据用户查询
    public List<LearnPlan> searchPlanByUserName(String username);

    List<LearnPlan> getPlansByUserId(Integer userId);
}
