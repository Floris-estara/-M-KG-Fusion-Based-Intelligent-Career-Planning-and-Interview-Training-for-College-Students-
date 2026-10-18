package com.course.c202312010708.coursedesign.service;

import com.course.c202312010708.coursedesign.model.Career;
import com.course.c202312010708.coursedesign.model.User;
import com.course.c202312010708.coursedesign.model.UserAssessment;
import com.github.pagehelper.PageInfo;

import java.util.List;

public interface AssessService {
    public List<UserAssessment> getAllUserassessment();
    public int deleteUserassessment(int id);
    public int addUserassessment(UserAssessment userAssessment);
    public int updateUserassessment(UserAssessment userAssessmen);
    public List<UserAssessment> searchAssessmentByName(String username);
    //分页
    public PageInfo<UserAssessment> getAllAssessmentByPage(int pageNum, int pageSize);
}
