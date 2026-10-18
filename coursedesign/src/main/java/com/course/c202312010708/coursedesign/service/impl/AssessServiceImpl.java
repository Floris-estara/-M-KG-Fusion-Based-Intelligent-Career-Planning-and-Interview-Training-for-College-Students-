package com.course.c202312010708.coursedesign.service.impl;

import lombok.extern.slf4j.Slf4j;

import com.course.c202312010708.coursedesign.mapper.AiAssessmentMapper;
import com.course.c202312010708.coursedesign.mapper.AssessmentMapper;
import com.course.c202312010708.coursedesign.mapper.CareerMatchResultMapper;
import com.course.c202312010708.coursedesign.model.Career;
import com.course.c202312010708.coursedesign.model.User;
import com.course.c202312010708.coursedesign.model.UserAssessment;
import com.course.c202312010708.coursedesign.service.AssessService;
import com.course.c202312010708.coursedesign.service.CareerService;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;


import java.util.List;
@Service
@Slf4j
public class AssessServiceImpl implements AssessService {

    @Autowired
    private AssessmentMapper assessmentMapper;

    @Autowired
    private AiAssessmentMapper aiAssessmentMapper;

    @Override
    public List<UserAssessment> getAllUserassessment() {
        return assessmentMapper.getAllUserassessment();
    }

    @Override
    public int deleteUserassessment(int id) {
        log.info("Service层删除测评ID: " + id); // 添加调试日志

        try {
            // 按照外键依赖顺序删除：
            // 1. 先删除AI问答记录
            try {
                int qaResult = aiAssessmentMapper.deleteAiQaRecords(id);
                log.info("删除AI问答记录结果: " + qaResult);
            } catch (Exception e) {
                System.err.println("删除AI问答记录失败，但继续: " + e.getMessage());
            }

            // 2. 再删除AI测评详情
            try {
                int detailResult = assessmentMapper.deleteAiAssessmentDetail(id);
                log.info("删除AI测评详情结果: " + detailResult);
            } catch (Exception e) {
                System.err.println("删除AI测评详情失败，但继续: " + e.getMessage());
            }

            // 3. 最后删除用户测评记录
            int result = assessmentMapper.deleteUserassessment(id);
            log.info("删除用户测评记录结果: " + result);

            return result;
        } catch (Exception e) {
            System.err.println("删除测评失败: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("删除测评失败: " + e.getMessage());
        }
    }

    @Override
    public int addUserassessment(UserAssessment userAssessment) {
        return assessmentMapper.addUserassessment(userAssessment);
    }

    @Override
    public int updateUserassessment(UserAssessment userAssessment) {
        return assessmentMapper.updateUserassessment(userAssessment);
    }

    @Override
    public List<UserAssessment> searchAssessmentByName(String username) {
        return assessmentMapper.searchAssessmentByName(username);
    }

    @Override
    public PageInfo<UserAssessment> getAllAssessmentByPage(int pageNum, int pageSize) {
        PageHelper.startPage(pageNum,pageSize);
        List<UserAssessment> list = assessmentMapper.getAllUserassessment();
        return new  PageInfo<>(list);
    }


}
