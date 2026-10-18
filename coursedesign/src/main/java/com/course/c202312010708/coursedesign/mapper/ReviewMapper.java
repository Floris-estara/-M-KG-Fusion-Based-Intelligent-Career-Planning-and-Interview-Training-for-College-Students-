package com.course.c202312010708.coursedesign.mapper;

import com.course.c202312010708.coursedesign.model.*;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

//注意重要@Mapper
@Mapper
public interface ReviewMapper {

    // === 会话相关操作 ===
    int addReviewSession(ReviewSession session);
    ReviewSession getReviewSessionById(String id);
    ReviewSession getActiveReviewSessionByUserId(String userId);
    int updateReviewSession(ReviewSession session);
    int updateSessionProgress(@Param("sessionId") String sessionId,
                              @Param("completedQuestions") int completedQuestions);
    List<ReviewSession> getReviewHistoryByUserId(@Param("userId") String userId,
                                                 @Param("limit") Integer limit);

    // === 问题相关操作 ===
    int addReviewQuestion(ReviewQuestion question);
    List<ReviewQuestion> getQuestionsBySessionId(String sessionId);
    int getNextQuestionNumber(String sessionId);

    // 新增：根据ID获取问题
    ReviewQuestion getQuestionById(String id);

    // 新增：获取最大问题序号
    Integer getMaxQuestionNumber(String sessionId);

    // === 选项相关操作 ===
    int addQuestionOption(QuestionOption option);
    int batchAddQuestionOptions(List<QuestionOption> options);
    List<QuestionOption> getOptionsByQuestionId(String questionId);

    // === 答案相关操作 ===
    int addUserAnswer(UserAnswer answer);
    int updateUserAnswer(UserAnswer answer);
    UserAnswer getAnswerBySessionAndQuestion(@Param("sessionId") String sessionId,
                                             @Param("questionId") String questionId);
    List<UserAnswer> getAnswersBySessionId(String sessionId);
    int countAnsweredQuestions(String sessionId);
}
