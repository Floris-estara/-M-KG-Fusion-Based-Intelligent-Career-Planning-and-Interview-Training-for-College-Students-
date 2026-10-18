package com.course.c202312010708.coursedesign.mapper;

import com.course.c202312010708.coursedesign.model.*;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Mapper
public interface CareerMapper {

    //用户职业匹配--一对多  增删改查（一个用户多个职业）
    /*
    * 查找：用户+匹配表+职业
    * 添加：用户+匹配
    * 删除：删除
    * 修改：
    * */
    public List<User> searchUserCareer();

    // 支持搜索参数的方法
    public List<User> searchUserCareerWithParams(
        @Param("username") String username,
        @Param("careerName") String careerName,
        @Param("isFavorite") Integer isFavorite
    );
    public int addUserCareer(UserCareer userCareer);
    public int deleteUserCareer(int id);
    public int updateUserCareer(UserCareer userCareer);
    public int updateFavorite(UserCareer userCareer);

    List<Map<String, Object>> countCareerMatchByCareerName();

    /** career_match_result.top1_job 分布（user_career_match 不可用时兜底） */
    List<Map<String, Object>> countCareerMatchByTop1Job();

    /** 管理端趋势：按日统计新增职业匹配记录 */
    List<Map<String, Object>> countCareerMatchesGroupedFrom(@Param("from") Date from);

}
