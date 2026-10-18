package com.course.c202312010708.coursedesign.controller;

import lombok.extern.slf4j.Slf4j;

import com.course.c202312010708.coursedesign.model.Career;
import com.course.c202312010708.coursedesign.model.Career1;
import com.course.c202312010708.coursedesign.model.UserAssessment;
import com.course.c202312010708.coursedesign.service.AssessService;
import com.course.c202312010708.coursedesign.service.CareerService;
import com.course.c202312010708.coursedesign.utils.Result;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
@CrossOrigin // 解决跨域问题（前后端分离必备）
@RestController
@Slf4j
public class AssessJSONController {

    @Autowired
    AssessService assessService;
    //查询所有结果
    @RequestMapping("getallassessment")
    public Result getallassessment(){
        //todo 登录校验
        List<UserAssessment> result=assessService.getAllUserassessment();
        return Result.ok().put("data",result);
    }

    @RequestMapping("deleteassessmentbyid")
    public Result deleteassessmentbyid(int id){
        //todo 登录校验
        log.info("删除测评ID: " + id); // 添加调试日志
        try {
            int result=assessService.deleteUserassessment(id);
            log.info("删除结果: " + result); // 添加调试日志
            if(result>0){
                return Result.ok("删除成功");
            }
            return Result.error("删除失败：未找到记录或删除失败");
        } catch (Exception e) {
            System.err.println("删除测评异常: " + e.getMessage()); // 添加错误日志
            e.printStackTrace();
            return Result.error("删除失败：" + e.getMessage());
        }
    }


    @RequestMapping("addassessment")
    public Result addcareer1(int user_id,String assessment_type,String device_type
            , String ip_address, String assessment_status){
        //todo
        UserAssessment userAssessment=new UserAssessment();
        userAssessment.setUser_id(user_id);
        userAssessment.setAssessment_type(assessment_type);
        userAssessment.setDevice_type(device_type);
        userAssessment.setIp_address(ip_address);
        userAssessment.setAssessment_status(assessment_status);
        userAssessment.setCreate_by("admin");
        int result=assessService.addUserassessment(userAssessment);
        if(result>0){
            return Result.ok("添加成功");
        }
        return Result.error("添加失败");
    }

    @RequestMapping("updateassessment")
    public Result updateassessment(UserAssessment userAssessment){
        int result=assessService.updateUserassessment(userAssessment);
        if(result>0){
            return Result.ok("更新成功");
        }else{
            return Result.error("更新失败");
        }
    }

    @RequestMapping("assessmentlistbyname")
    public Result careerlistbyname(String name){
        List<UserAssessment> assessmentList=assessService.searchAssessmentByName(name);
        return Result.ok().put("data", assessmentList);
    }


    @RequestMapping("assessmentbypage")
    public Result assessmentbypage(int pageNum, int pageSize){
        PageInfo<UserAssessment> assessmentList=assessService.getAllAssessmentByPage(pageNum, pageSize);
        return Result.ok().put("data", assessmentList);
    }



}
