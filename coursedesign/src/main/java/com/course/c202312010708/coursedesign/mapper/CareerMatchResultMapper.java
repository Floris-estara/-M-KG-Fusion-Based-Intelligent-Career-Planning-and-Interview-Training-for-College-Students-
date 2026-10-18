package com.course.c202312010708.coursedesign.mapper;

import com.course.c202312010708.coursedesign.model.CareerMatchResult;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface CareerMatchResultMapper {

    // 新增匹配结果（返回影响行数）
    public int addCareerMatchResult(CareerMatchResult careerMatchResult);

    // 根据匹配ID查询匹配结果（返回单个实体）
    public CareerMatchResult selectCareerMatchResultByMatchId(Integer matchId);

    // 分页+搜索：关联查询匹配结果+差距分析（返回列表，PageHelper 分页）
    public List<CareerMatchResult> selectMatchWithGapByPage(
            @Param("top1Job") String top1Job,
            @Param("minScore") BigDecimal minScore
    );

    // 更新匹配结果（返回是否成功）
    public boolean updateCareerMatchResult(CareerMatchResult careerMatchResult);

    // 根据匹配ID删除匹配结果（返回影响行数）
    public int deleteCareerMatchResultByMatchId(Integer matchId);

    // 搜索：根据职业名称/最低分数查询（非分页版）
    public List<CareerMatchResult> searchCareerMatchResultByCondition(
            @Param("top1Job") String top1Job,
            @Param("minScore") BigDecimal minScore
    );

    // 根据用户ID查询最新匹配结果
    public List<CareerMatchResult> getCareerMatchByUserId(@Param("userId") Integer userId);

    // 更新收藏状态
    public int updateFavoriteStatus(@Param("matchId") Integer matchId, @Param("isFavorite") Integer isFavorite);
}