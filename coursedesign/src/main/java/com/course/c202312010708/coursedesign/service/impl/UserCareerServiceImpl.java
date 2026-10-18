package com.course.c202312010708.coursedesign.service.impl;


import com.course.c202312010708.coursedesign.mapper.CareerMapper;
import com.course.c202312010708.coursedesign.model.User;
import com.course.c202312010708.coursedesign.model.UserCareer;
import com.course.c202312010708.coursedesign.service.UserCareerService;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
@Service
public class UserCareerServiceImpl implements UserCareerService {

    @Autowired
    private CareerMapper careerMapper;


    @Override
    public PageInfo<User> searchUserCareer(int pageNum, int pageSize) {
        PageHelper.startPage(pageNum,pageSize);
        List<User> list = careerMapper.searchUserCareer();
        return new  PageInfo<>(list);
    }

    @Override
    public PageInfo<User> searchUserCareer(int pageNum, int pageSize, String username, String careerName, Integer isFavorite) {
        PageHelper.startPage(pageNum, pageSize);
        List<User> list = careerMapper.searchUserCareerWithParams(username, careerName, isFavorite);
        return new PageInfo<>(list);
    }

    @Override
    public int deleteUserCareer(int id) {
        return careerMapper.deleteUserCareer(id);
    }

    @Override
    public int addUserCareer(UserCareer userCareer) {
        return careerMapper.addUserCareer(userCareer);
    }

    @Override
    public int updateUserCareer(UserCareer userCareer) {
        return careerMapper.updateUserCareer(userCareer);
    }

    @Override
    public int updateFavorite(UserCareer userCareer) {
        return careerMapper.updateFavorite(userCareer);
    }
}
