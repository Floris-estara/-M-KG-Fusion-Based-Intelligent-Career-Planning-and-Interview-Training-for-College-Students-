package com.course.c202312010708.coursedesign.vo;

import com.course.c202312010708.coursedesign.model.InterviewQuestion;
import com.course.c202312010708.coursedesign.model.InterviewReport;
import com.course.c202312010708.coursedesign.model.SimulationInterview;
import lombok.Data;
import java.util.List;

@Data
public class InterviewVO {
    private SimulationInterview interview; // 面试基本信息
    private List<InterviewQuestion> questions; // 该面试的所有问题
    private InterviewReport report; // 该面试的报告（可能为null）
}