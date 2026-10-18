package com.course.c202312010708.coursedesign.mapper;

import com.course.c202312010708.coursedesign.model.InterviewQuestionBank;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface InterviewQuestionBankMapper {

    /** 随机抽取技术题（排除职业规划类） */
    List<InterviewQuestionBank> selectRandomTechnical(@Param("limit") int limit);

    /** 按分类随机抽取 */
    List<InterviewQuestionBank> selectRandomByCategory(@Param("category") String category, @Param("limit") int limit);
}
