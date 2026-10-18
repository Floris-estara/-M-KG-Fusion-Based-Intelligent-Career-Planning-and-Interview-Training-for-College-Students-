package com.course.c202312010708.coursedesign.mapper;



import com.course.c202312010708.coursedesign.model.SkillGap;
import com.course.c202312010708.coursedesign.model.User;
import com.course.c202312010708.coursedesign.model.UserCareer;
import com.course.c202312010708.coursedesign.model.UserDetail;
import com.course.c202312010708.coursedesign.model.UserPortrait;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

//注意注解
//实现写到配置文件中
@Mapper
public interface UserMapper {

//    public boolean updateUserAndPortrait(User user, UserPortrait portrait);
    public int addUser(User user);
    public int addUserPortrait(UserPortrait user);
    public List<User> getAllUsers();

    /**
     * 后台分页列表：可选用户名模糊、角色精确、状态（1=正常含 null，0=禁用）
     */
    List<User> selectUsersWithFilters(@Param("searchKeyword") String searchKeyword,
                                      @Param("role") String role,
                                      @Param("status") Integer status);
    public int deleteUserById(int user_id);
    public int deletePortrait(int user_id);
    public List<User> searchUsersByUserName(String username);
    //查找用户精确查找
    public User getUserByUserName(String username);
    public User getUserDetailByUserName(String username);
    public User getUserPortraitByUserName(String username);
    public User getUserReportByUserName(String username);
    public User getUserLearnByUserName(String username);
    public boolean updateUser(User user);                                        // 修改用户信息
    public boolean updateUserPortrait(UserPortrait userPortrait);
    public int insertUserDetail(UserDetail userDetail);
    public int updateUserDetail(UserDetail userDetail);
    public UserPortrait getPortraitByUserId(Integer user_id);
    public User selectUserById(Integer user_id);

    //用户详细信息
    public User selectUserAllInfo(int user_id);

    public List<User> selectDetail();

    public List<User> selectDetailbyname(String name);

    public List<User> searchUserCareerByName(String name);

    public List<User> searchUserPlanDetailByName(String name);

    public List<UserCareer> searchskillgapByid(int match_id);

    /**
     * 按用户 + 报告写入的 top1 岗位名，解析 career_match_result.match_id（解决卡片 match_id 与差距表不一致时拉不到数据）
     */
    Integer findMatchIdByUserIdAndTopJob(@Param("userId") int userId, @Param("topJob") String topJob);

    int insertSkillGapAnalysis(SkillGap gap);

    // 更新用户状态
    public int updateUserStatus(@Param("user_id") Integer user_id, @Param("status") Integer status);

    // 为所有status为null的用户设置默认状态
    public int setDefaultStatusForNullUsers();

    /** 统计自 start 起按日新增用户（day -> cnt，日期为 java.sql.Date） */
    List<Map<String, Object>> countNewUsersGroupedFrom(@Param("start") java.util.Date start);

}
