package com.course.c202312010708.coursedesign.mapper;

import com.course.c202312010708.coursedesign.model.UnifiedDecisionLog;
import com.course.c202312010708.coursedesign.model.UnifiedFeatureSnapshot;
import com.course.c202312010708.coursedesign.model.UnifiedPolicyStat;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface UnifiedEngineMapper {

    int insertFeatureSnapshot(UnifiedFeatureSnapshot snapshot);

    int insertDecisionLog(UnifiedDecisionLog log);

    List<UnifiedDecisionLog> selectLatestDecisionByUserId(@Param("userId") Integer userId, @Param("limit") Integer limit);

    List<UnifiedPolicyStat> selectAllPolicyStats();

    int insertPolicyStat(UnifiedPolicyStat stat);

    int updatePolicyStat(UnifiedPolicyStat stat);

    UnifiedDecisionLog selectLatestUnappliedDecisionByUserId(@Param("userId") Integer userId);

    int markDecisionFeedbackApplied(@Param("id") Integer id,
                                    @Param("observedReward") Double observedReward,
                                    @Param("feedbackApplied") Integer feedbackApplied);

    List<Map<String, Object>> selectVersionMetrics(@Param("decisionVersion") String decisionVersion,
                                                   @Param("limit") Integer limit);
}
