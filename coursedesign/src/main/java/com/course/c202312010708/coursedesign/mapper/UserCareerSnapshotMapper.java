package com.course.c202312010708.coursedesign.mapper;

import com.course.c202312010708.coursedesign.model.UserCareerSnapshot;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserCareerSnapshotMapper {

    UserCareerSnapshot selectByUserId(@Param("userId") Integer userId);

    int upsert(@Param("userId") Integer userId,
               @Param("snapshotJson") String snapshotJson,
               @Param("schemaVersion") String schemaVersion);
}
