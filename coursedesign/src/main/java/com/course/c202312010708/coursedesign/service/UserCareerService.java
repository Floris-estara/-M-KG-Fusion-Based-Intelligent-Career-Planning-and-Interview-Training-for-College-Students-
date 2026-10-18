package com.course.c202312010708.coursedesign.service;

import com.course.c202312010708.coursedesign.model.User;
import com.course.c202312010708.coursedesign.model.UserCareer;
import com.github.pagehelper.PageInfo;

import java.util.List;

public interface UserCareerService {


    PageInfo<User> searchUserCareer(int pageNum, int pageSize);

    // 支持搜索参数的方法
    PageInfo<User> searchUserCareer(int pageNum, int pageSize, String username, String careerName, Integer isFavorite);
    public int deleteUserCareer(int id);
    public int addUserCareer(UserCareer userCareer);
    public int updateUserCareer(UserCareer userCareer);
    public int updateFavorite(UserCareer userCareer);
}
