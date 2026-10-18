package com.course.c202312010708.coursedesign.service;


import com.course.c202312010708.coursedesign.model.User;
import com.course.c202312010708.coursedesign.model.UserCareer;
import com.course.c202312010708.coursedesign.model.UserDetail;
import com.course.c202312010708.coursedesign.model.UserPortrait;
import com.github.pagehelper.PageInfo;

import java.util.List;

public interface UserService {

    public boolean updateUserAndPortrait(User user, UserPortrait portrait);
    public List<User> searchUsersByUserName(String username);
    public List<User> getAllUsers();
    public boolean deleteUserAndPortrait(int user_id);
    public boolean addUserAndPortrait(User user);
    public PageInfo<User> getAllUserByPage(int pageNum, int pageSize);

    /** 后台用户列表：关键词（用户名模糊）、角色、状态（1=正常含 null，0=禁用），均可为空表示不限 */
    PageInfo<User> getUsersByPageWithFilters(String searchKeyword, String role, Integer status, int pageNum, int pageSize);
    //public boolean updateUserAndPortrait(User user,UserPortrait portrait);
    public User getUserById(Integer user_id);
    public User login(String username,String password);
    public User selectUserAllInfo(int user_id);
    public List<User> selectDetail();
    public PageInfo<User> getDetailByPage(int pageNum, int pageSize);
    public List<User> selectDetailbyname(String name);
    public int addUser(User user);
    public User getUserDetailByUserName(String username);
    public User getUserPortraitByUserName(String username);
    public User getUserReportByUserName(String username);
    public User getUserLearnByUserName(String username);

    public List<User> searchUserCareerByName(String name);

    public List<User> searchUserPlanDetailByName(String name);
    public List<UserCareer> searchskillgapByid(int match_id);

    /** 先按 match_id 查差距；为空时按用户+岗位名在 career_match_result 中解析另一条 match_id 再查 */
    List<UserCareer> searchSkillGapsWithFallback(int matchId, int userId, String topJobName);

    // 新增CRUD相关方法
    public boolean updateUser(User user);
    public User getUserByUserName(String username);
    public PageInfo<User> searchUsersByUserNameWithPagination(String username, int pageNum, int pageSize);

    // 强制删除用户及其所有相关数据
    public boolean forceDeleteUser(Integer userId);

    // 更新用户状态
    public boolean updateUserStatus(Integer user_id, Integer status);

    // 为所有status为null的用户设置默认状态
    public int setDefaultStatusForNullUsers();

    // 删除用户画像（保留用户账号）
    public boolean deleteUserPortrait(Integer user_id);
    public boolean upsertUserDetail(UserDetail detail);

}
