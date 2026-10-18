package com.course.c202312010708.coursedesign.mapper;

import com.course.c202312010708.coursedesign.model.LearnPlan;
import org.apache.ibatis.annotations.Param;
import com.course.c202312010708.coursedesign.model.UserAssessment;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface LearnPlanMapper {
    // 新增
    public int addUserPlan(LearnPlan learnPlan);

    //删除
    public int deleteUserPlan(int id);

    // 更新
    public int updateUserPlan(LearnPlan learnPlan);

    // 查询
    public List<LearnPlan> getAllUserPlan();

    //分页
    //根据用户查询
    public List<LearnPlan> searchPlanByUserName(String username);

    List<LearnPlan> selectByUserId(@Param("userId") Integer userId);

    int updateTaskStatus(@Param("taskId") Integer taskId,
                         @Param("planId") Integer planId,
                         @Param("status") Integer status,
                         @Param("lastLearnTime") String lastLearnTime,
                         @Param("actualCompleteTime") String actualCompleteTime,
                         @Param("learnDuration") String learnDuration,
                         @Param("notes") String notes);

    int refreshPlanProgressByPlanId(@Param("planId") Integer planId);

    Integer findMaxScheduledWeekByPlanId(@Param("planId") Integer planId);

    Integer countLearningPlanDetailByTaskName(@Param("planId") Integer planId,
                                              @Param("taskName") String taskName);

    int insertAutoTuneLearningTask(@Param("planId") Integer planId,
                                   @Param("moduleName") String moduleName,
                                   @Param("taskName") String taskName,
                                   @Param("taskType") Integer taskType,
                                   @Param("skillId") Integer skillId,
                                   @Param("resourceId") Integer resourceId,
                                   @Param("estimatedHours") String estimatedHours,
                                   @Param("scheduledMonth") Integer scheduledMonth,
                                   @Param("scheduledWeek") Integer scheduledWeek,
                                   @Param("status") Integer status,
                                   @Param("progressContribution") Integer progressContribution,
                                   @Param("notes") String notes);
}
