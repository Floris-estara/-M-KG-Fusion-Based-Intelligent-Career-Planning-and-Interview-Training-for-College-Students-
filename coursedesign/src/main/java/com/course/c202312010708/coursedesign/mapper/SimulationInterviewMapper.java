package com.course.c202312010708.coursedesign.mapper;

import com.course.c202312010708.coursedesign.model.SimulationInterview;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Mapper
public interface SimulationInterviewMapper {
    void insert(SimulationInterview interview);
    SimulationInterview selectById(Integer id);
    List<SimulationInterview> selectByUserId(Integer userId);
    int updateById(SimulationInterview interview);
    List<SimulationInterview> selectAll();
    List<SimulationInterview> selectByCondition(Map<String, Object> params); // 新增
    int deleteById(Integer id);

    int countAll();

    List<Map<String, Object>> countInterviewsGroupedFrom(@Param("from") Date from);
}