package com.course.c202312010708.coursedesign.mapper;

import com.course.c202312010708.coursedesign.model.UserCareerEvent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserCareerEventMapper {

    int insert(UserCareerEvent row);

    List<UserCareerEvent> listByUserId(@Param("userId") Integer userId, @Param("limit") int limit);
}
