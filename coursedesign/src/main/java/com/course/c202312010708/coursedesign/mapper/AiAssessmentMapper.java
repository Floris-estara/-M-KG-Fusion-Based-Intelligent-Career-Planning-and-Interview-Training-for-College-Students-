package com.course.c202312010708.coursedesign.mapper;

import com.course.c202312010708.coursedesign.model.AiAssessmentDetail;
import com.course.c202312010708.coursedesign.model.AiQaRecord;
import com.course.c202312010708.coursedesign.model.UserAssessment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AiAssessmentMapper {

    // ========== AiAssessmentDetail ==========

    int addAiAssessmentDetail(AiAssessmentDetail detail);

    AiAssessmentDetail getAiDetailByAssessmentId(Long assessmentId);

    int updateDialogueHistory(@Param("id") Long id, @Param("dialogueHistory") String dialogueHistory);

    /** 更新会话状态（动态测评核心状态机） */
    int updateSessionState(@Param("assessmentId") Long assessmentId, @Param("sessionState") String sessionState);

    /** 更新token消耗 */
    int updateTokenUsage(@Param("assessmentId") Long assessmentId, @Param("tokenUsage") Integer tokenUsage);

    // ========== UserAssessment ==========

    List<UserAssessment> getAssessmentsByUserId(@Param("userId") Integer userId);

    List<UserAssessment> getAiAssessmentsByUserId(@Param("userId") Integer userId);

    // ========== AiQaRecord ==========

    int addAiQaRecord(AiQaRecord record);

    /** 更新用户答案、AI评价和维度得分 */
    int updateUserAnswer(@Param("assessmentId") Long assessmentId,
                         @Param("questionSequence") Integer questionSequence,
                         @Param("userAnswer") String userAnswer);

    /** 更新AI对本题的评估结果 */
    int updateQaEvaluation(@Param("assessmentId") Long assessmentId,
                           @Param("questionSequence") Integer questionSequence,
                           @Param("dimensionScores") String dimensionScores,
                           @Param("aiEvaluation") String aiEvaluation);

    List<AiQaRecord> getQaRecordsByAssessmentId(Long assessmentId);

    Integer getMaxAnsweredSequence(Long assessmentId);

    Integer getCurrentSequence(Long assessmentId);

    int deleteAiQaRecords(Integer id);
}
