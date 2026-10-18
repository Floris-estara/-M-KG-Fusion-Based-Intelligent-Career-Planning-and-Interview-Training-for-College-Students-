package com.course.c202312010708.coursedesign.mapper;

import com.course.c202312010708.coursedesign.model.LearningTrace;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface LearningTraceMapper {
    int insertTrace(LearningTrace trace);

    List<LearningTrace> selectByUserId(@Param("userId") Integer userId);

    List<LearningTrace> selectRecentByPlanId(@Param("planId") Integer planId, @Param("limit") Integer limit);

    List<LearningTrace> selectRecentForAdmin(@Param("limit") int limit, @Param("userId") Integer userId);
}
