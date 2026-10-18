package com.course.c202312010708.coursedesign.model;

import lombok.Data;
import java.util.Date;

@Data
public class CareerGapAnalysis {
    private Integer gapId;         // 差距分析ID（对应表中gap_id）
    private Integer matchId;       // 关联匹配ID（对应表中match_id）
    private String skillGap;       // 技能缺口（对应表中skill_gap）
    private String requiredCourse; // 需补充课程（对应表中required_course）
    private String requiredCertificate; // 需考取证书（对应表中required_certificate）
    private String softSkillGap;   // 软技能缺口（对应表中soft_skill_gap）
    private String fileUrl;        // 上传文件路径（对应表中file_url，加分项）
    private Date analysisTime;     // 分析时间（对应表中analysis_time）
}