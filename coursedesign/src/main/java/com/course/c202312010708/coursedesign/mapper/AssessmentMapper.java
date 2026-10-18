package com.course.c202312010708.coursedesign.mapper;

import com.course.c202312010708.coursedesign.model.Career;
import com.course.c202312010708.coursedesign.model.CareerGapAnalysis;
import com.course.c202312010708.coursedesign.model.User;
import com.course.c202312010708.coursedesign.model.UserAssessment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Mapper
public interface AssessmentMapper {

    // 新增评估（返回影响行数）
    public int addUserassessment(UserAssessment userAssessment);

    //删除评估
    public int deleteUserassessment(int id);

    //删除AI测评详情
    public int deleteAiAssessmentDetail(int id);

    /** 按主键查测评（含 resultMap，id ↔ assessment_id） */
    UserAssessment selectUserAssessmentById(@Param("id") Long id);

    // 更新评估
    public int updateUserassessment(UserAssessment userAssessmen);

    // 查询所有差距分析（可选，和 UserMapper 的 getAllUsers 对应）
    public List<UserAssessment> getAllUserassessment();

    //分页

    //根据用户查询
    public List<UserAssessment> searchAssessmentByName(String username);

    List<UserAssessment> getAssessmentsByUserId(@Param("userId") Integer userId);
    List<UserAssessment> getAiAssessmentsByUserId(@Param("userId") Integer userId);

    List<Map<String, Object>> countAssessmentByType();

    /** 从指定时间起按自然日统计测评会话数（用于管理端近 7 日趋势） */
    List<Map<String, Object>> countAssessmentsGroupedFrom(@Param("from") Date from);

    List<Map<String, Object>> selectTopUsersByAssessmentCount(@Param("limit") int limit);

    List<Map<String, Object>> selectRecentAssessmentsForAdmin(@Param("limit") int limit,
                                                               @Param("userId") Integer userId);

}