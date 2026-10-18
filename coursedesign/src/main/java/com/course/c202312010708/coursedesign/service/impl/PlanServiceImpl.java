package com.course.c202312010708.coursedesign.service.impl;

import com.course.c202312010708.coursedesign.mapper.AssessmentMapper;
import com.course.c202312010708.coursedesign.mapper.LearnPlanMapper;
import com.course.c202312010708.coursedesign.model.LearnPlan;
import com.course.c202312010708.coursedesign.model.User;
import com.course.c202312010708.coursedesign.model.UserAssessment;
import com.course.c202312010708.coursedesign.service.PlanService;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
@Service
public class PlanServiceImpl implements PlanService {

    @Autowired
    private LearnPlanMapper learnPlanMapper;

    @Override
    public int addUserPlan(LearnPlan learnPlan) {
        return learnPlanMapper.addUserPlan(learnPlan);
    }

    @Override
    public int deleteUserPlan(int id) {
        return learnPlanMapper.deleteUserPlan(id);
    }

    @Override
    public int updateUserPlan(LearnPlan learnPlan) {
        return learnPlanMapper.updateUserPlan(learnPlan);
    }

    @Override
    public List<LearnPlan> getAllUserPlan() {
        return learnPlanMapper.getAllUserPlan();
    }

    @Override
    public PageInfo<LearnPlan> getAllPlanByPage(int pageNum, int pageSize) {
        PageHelper.startPage(pageNum,pageSize);
        List<LearnPlan> list = learnPlanMapper.getAllUserPlan();
        return new  PageInfo<>(list);
    }


    @Override
    public List<LearnPlan> searchPlanByUserName(String username) {
        return learnPlanMapper.searchPlanByUserName(username);
    }

    @Override
    public List<LearnPlan> getPlansByUserId(Integer userId) {
        return learnPlanMapper.selectByUserId(userId);
    }
}
