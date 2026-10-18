package com.course.c202312010708.coursedesign.mapper;

import com.course.c202312010708.coursedesign.model.AssessmentReport;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AssessmentReportMapper {

    // 新增测评报告
    int addAssessmentReport(AssessmentReport report);

    // 根据测评ID查询报告
    AssessmentReport getByAssessmentId(@Param("assessmentId") Long assessmentId);

    // 根据报告ID查询
    AssessmentReport getById(@Param("reportId") Long reportId);

    // 根据用户ID查询报告列表
    List<AssessmentReport> getByUserId(@Param("userId") Integer userId);

    // 更新测评报告
    int updateAssessmentReport(AssessmentReport report);

    // 删除测评报告
    int deleteAssessmentReport(@Param("reportId") Long reportId);

    // 增加下载次数
    int incrementDownloadCount(@Param("reportId") Long reportId);

    // 更新用户反馈
    int updateUserFeedback(@Param("reportId") Long reportId, @Param("feedback") Integer feedback);

    // 获取用户最新报告
    AssessmentReport getLatestByUserId(@Param("userId") Integer userId);

    // 分页查询报告
    List<AssessmentReport> getReportsByPage(@Param("userId") Integer userId,
                                            @Param("offset") Integer offset,
                                            @Param("limit") Integer limit);
}