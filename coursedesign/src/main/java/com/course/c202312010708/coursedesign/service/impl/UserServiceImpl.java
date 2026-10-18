package com.course.c202312010708.coursedesign.service.impl;


import com.course.c202312010708.coursedesign.mapper.AssessmentReportMapper;
import com.course.c202312010708.coursedesign.mapper.UserMapper;
import com.course.c202312010708.coursedesign.model.AssessmentReport;
import com.course.c202312010708.coursedesign.model.SkillGap;
import com.course.c202312010708.coursedesign.model.UserCareer;
import com.course.c202312010708.coursedesign.model.User;
import com.course.c202312010708.coursedesign.model.UserDetail;
import com.course.c202312010708.coursedesign.model.UserPortrait;
import com.course.c202312010708.coursedesign.service.UserService;
import com.course.c202312010708.coursedesign.utils.RoleConstants;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

//control调用service调用mapper

//类实现接口--重写方法
//Service Componet Spring 容器创建对象的实例
@Service
public class UserServiceImpl implements UserService {


    @Autowired
    UserMapper userMapper;

    @Autowired
    AssessmentReportMapper assessmentReportMapper;

    @Override
    public List<User> getAllUsers() {
        return userMapper.getAllUsers();
    }

    @Transactional //确保方法执行，事务是原子的，（多张表操作使用事务）一一对应，要么同时执行成功，要么同时失败
    @Override
    public boolean deleteUserAndPortrait(int user_id) {
        //先删除画像再删用户
        int result1= userMapper.deletePortrait(user_id);
        if(result1>0){
            return userMapper.deleteUserById(user_id)>0;
        }
        return false;
    }

    @Transactional
    @Override
    public boolean addUserAndPortrait(User user) {
        int result= userMapper.addUser(user);
        UserPortrait userPortrait=user.getPortrait();
        userPortrait.setUser_id(user.getUser_id());
        if(result>0){
            return userMapper.addUserPortrait(userPortrait)>0;
        }
        return false;
    }

    @Override
    public PageInfo<User> getAllUserByPage(int pageNum, int pageSize) {
        PageHelper.startPage(pageNum,pageSize);
        List<User> list = userMapper.getAllUsers();
        return new  PageInfo<>(list);
    }

    @Override
    public PageInfo<User> getUsersByPageWithFilters(String searchKeyword, String role, Integer status, int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        List<User> list = userMapper.selectUsersWithFilters(searchKeyword, role, status);
        return new PageInfo<>(list);
    }

    @Transactional
    @Override
    public boolean updateUserAndPortrait(User user, UserPortrait portrait) {
        portrait.setUser_id(user.getUser_id());

        // 如果用户信息有变化，先更新用户信息
        if (hasUserChanges(user)) {
            boolean userResult = userMapper.updateUser(user);
            if (!userResult) {
                return false;
            }
        }

        // 检查画像是否存在
        User existingUser = userMapper.selectUserAllInfo(user.getUser_id());
        if (existingUser == null) {
            return false;
        }

        // 如果画像不存在，先插入画像记录
        if (existingUser.getPortrait() == null) {
            return userMapper.addUserPortrait(portrait) > 0;
        }

        // 更新画像信息
        return userMapper.updateUserPortrait(portrait);
    }

    /**
     * 检查用户对象是否有需要更新的字段
     */
    private boolean hasUserChanges(User user) {
        // 这里可以添加更详细的逻辑来检查哪些字段发生了变化
        // 简化实现：如果有任何非空字段，就认为需要更新
        return user.getUsername() != null ||
               user.getPassword() != null ||
               user.getEmail() != null ||
               user.getAge() > 0 ||
               user.getAvatar() != null;
    }

    @Override
    public List<User> searchUsersByUserName(String username) {
        return userMapper.searchUsersByUserName(username);
    }

    @Override
    public User getUserById(Integer user_id) {
        return userMapper.selectUserById(user_id); // 调用Mapper的查询方法
    }

    @Override
    public User selectUserAllInfo(int user_id) {
        return userMapper.selectUserAllInfo(user_id);
    }

    @Override
    public List<User> selectDetail() {
        return userMapper.selectDetail();
    }

    @Override
    public User login(String username, String password) {
        //数据库查出的数据
        User user=userMapper.getUserByUserName(username);
        //password 加密
        if(user!=null && user.getPassword().equals(password)){
            return user;
        }
        return null;
    }

    @Override
    public PageInfo<User> getDetailByPage(int pageNum, int pageSize) {
        PageHelper.startPage(pageNum,pageSize);
        List<User> list = userMapper.selectDetail();
        return new  PageInfo<>(list);
    }

    @Override
    public List<User> selectDetailbyname(String username) {
        return userMapper.selectDetailbyname(username);
    }

    @Override
    public int addUser(User user) {
        if (user.getRole() == null || user.getRole().isBlank()) {
            user.setRole("普通用户");
        }
        return userMapper.addUser(user);
    }

    @Override
    public User getUserDetailByUserName(String username) {
        return userMapper.getUserDetailByUserName(username);
    }

    @Override
    public User getUserPortraitByUserName(String username) {
        return userMapper.getUserPortraitByUserName(username);
    }

    @Override
    public User getUserReportByUserName(String username) {
        User user = userMapper.getUserReportByUserName(username);
        if (user == null) {
            return null;
        }
        User named = userMapper.getUserByUserName(username);
        // User.user_id 为基本类型 int，不能与 null 比较
        if (named != null && named.getUser_id() > 0) {
            AssessmentReport latest = assessmentReportMapper.getLatestByUserId(named.getUser_id());
            user.setAssessmentReport(latest);
        }
        return user;
    }

    @Override
    public User getUserLearnByUserName(String username) {
        return userMapper.getUserLearnByUserName(username);
    }

    @Override
    public List<User> searchUserCareerByName(String name) {
        return userMapper.searchUserCareerByName(name);
    }

    @Override
    public List<User> searchUserPlanDetailByName(String name) {
        return userMapper.searchUserPlanDetailByName(name);
    }

    @Override
    public List<UserCareer> searchskillgapByid(int match_id) {
        return userMapper.searchskillgapByid(match_id);
    }

    @Override
    public List<UserCareer> searchSkillGapsWithFallback(int matchId, int userId, String topJobName) {
        List<UserCareer> first = userMapper.searchskillgapByid(matchId);
        if (hasSkillGapRows(first)) {
            return first;
        }
        if (topJobName == null || topJobName.isBlank()) {
            return first != null ? first : java.util.Collections.emptyList();
        }
        Integer alt = userMapper.findMatchIdByUserIdAndTopJob(userId, topJobName.trim());
        if (alt != null && alt != matchId) {
            List<UserCareer> second = userMapper.searchskillgapByid(alt);
            if (hasSkillGapRows(second)) {
                return second;
            }
        }
        return first != null ? first : java.util.Collections.emptyList();
    }

    private static boolean hasSkillGapRows(List<UserCareer> list) {
        if (list == null || list.isEmpty()) {
            return false;
        }
        UserCareer uc = list.get(0);
        return uc.getSkillGap() != null && !uc.getSkillGap().isEmpty();
    }

    // 新增CRUD相关方法的实现
    @Override
    public boolean updateUser(User user) {
        return userMapper.updateUser(user);
    }

    @Override
    public User getUserByUserName(String username) {
        return userMapper.getUserByUserName(username);
    }

    @Override
    public PageInfo<User> searchUsersByUserNameWithPagination(String username, int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        List<User> list = userMapper.searchUsersByUserName(username);
        return new PageInfo<>(list);
    }

    @Override
    @Transactional
    public boolean forceDeleteUser(Integer userId) {
        try {
            User u = userMapper.selectUserById(userId);
            if (u != null && RoleConstants.isAdminRole(u.getRole())) {
                return false;
            }

            // 1. 删除用户评估记录
            // 这里需要添加对应的删除逻辑

            // 2. 删除用户测评详情
            // 这里需要添加对应的删除逻辑

            // 3. 删除用户画像
            userMapper.deletePortrait(userId);

            // 4. 删除用户
            return userMapper.deleteUserById(userId) > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public boolean updateUserStatus(Integer user_id, Integer status) {
        try {
            return userMapper.updateUserStatus(user_id, status) > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public int setDefaultStatusForNullUsers() {
        try {
            return userMapper.setDefaultStatusForNullUsers();
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    @Override
    public boolean deleteUserPortrait(Integer user_id) {
        try {
            // 检查用户是否存在
            User user = userMapper.selectUserById(user_id);
            if (user == null) {
                return false;
            }

            // 检查用户是否有画像数据
            User userWithPortrait = userMapper.selectUserAllInfo(user_id);
            if (userWithPortrait == null || userWithPortrait.getPortrait() == null) {
                return false;
            }

            // 删除用户画像记录
            int result = userMapper.deletePortrait(user_id);
            return result > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    @Transactional
    public boolean upsertUserDetail(com.course.c202312010708.coursedesign.model.UserDetail detail) {
        if (detail == null) return false;
        User existing = userMapper.selectUserAllInfo(detail.getU_id());
        if (existing == null) return false;
        if (existing.getDetail() == null) {
            if (detail.getRole_type() == null) detail.setRole_type("用户");
            if (detail.getIndustry_preference() == null || detail.getIndustry_preference().trim().isEmpty()) detail.setIndustry_preference("未填写");
            if (detail.getEducation_background() == null || detail.getEducation_background().trim().isEmpty()) detail.setEducation_background("未填写");
            if (detail.getInternship_experience() == null) detail.setInternship_experience("");
            if (detail.getProfessional_cert() == null) detail.setProfessional_cert("");
            return userMapper.insertUserDetail(detail) > 0;
        }
        return userMapper.updateUserDetail(detail) > 0;
    }

}
