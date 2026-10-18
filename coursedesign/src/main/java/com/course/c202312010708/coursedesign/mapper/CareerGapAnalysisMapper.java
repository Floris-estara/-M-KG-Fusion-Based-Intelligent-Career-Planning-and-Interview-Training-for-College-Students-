package com.course.c202312010708.coursedesign.mapper;

import com.course.c202312010708.coursedesign.model.CareerGapAnalysis;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface CareerGapAnalysisMapper {

    // 新增差距分析（返回影响行数）
    public int addCareerGapAnalysis(CareerGapAnalysis careerGapAnalysis);

    // 根据匹配ID查询差距分析（返回单个实体）
    public CareerGapAnalysis selectCareerGapAnalysisByMatchId(Integer matchId);

    // 更新差距分析（返回是否成功）
    public boolean updateCareerGapAnalysis(CareerGapAnalysis careerGapAnalysis);

    // 根据匹配ID删除差距分析（返回影响行数）
    public int deleteCareerGapAnalysisByMatchId(Integer matchId);

    // 查询所有差距分析（可选，和 UserMapper 的 getAllUsers 对应）
    public List<CareerGapAnalysis> getAllCareerGapAnalysis();
}