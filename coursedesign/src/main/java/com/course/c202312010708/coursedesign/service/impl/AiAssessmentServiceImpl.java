package com.course.c202312010708.coursedesign.service.impl;

import com.course.c202312010708.coursedesign.mapper.*;
import com.course.c202312010708.coursedesign.model.*;
import com.course.c202312010708.coursedesign.service.AiAssessmentService;
import com.course.c202312010708.coursedesign.service.AiAssessmentAIService;
import com.course.c202312010708.coursedesign.service.BasicProfileGraphService;
import com.course.c202312010708.coursedesign.service.UnifiedEngineService;
import com.course.c202312010708.coursedesign.service.UserCareerTimelineService;
import com.course.c202312010708.coursedesign.utils.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@Slf4j
public class AiAssessmentServiceImpl implements AiAssessmentService {

    @Autowired
    private AssessmentMapper assessmentMapper;

    @Autowired
    private CareerMatchResultMapper careerMatchResultMapper;

    @Autowired
    private AiAssessmentMapper aiAssessmentMapper;

    @Autowired
    private com.course.c202312010708.coursedesign.mapper.UserMapper userMapper;

    @Autowired
    private AssessmentReportMapper reportMapper;

    @Autowired
    private BasicProfileGraphService basicProfileGraphService;

    @Autowired
    private AiAssessmentAIService aiAssessmentAIService;

    @Autowired
    private UnifiedEngineService unifiedEngineService;

    @Autowired(required = false)
    private UserCareerTimelineService userCareerTimelineService;

    @Value("${ai.node.base-url:http://127.0.0.1:3000}")
    private String nodeBaseUrl;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    @Transactional
    public Result initAiAssessment(Integer userId, String ipAddress, String deviceType, String quickResult) {
        try {
            quickResult = enrichQuickResultFromInitialPortrait(userId, quickResult);
            log.info("初始化AI测评，用户ID: {}, IP: {}, 设备: {}, 初测结果: {}", 
                    userId, ipAddress, deviceType, quickResult != null ? "有" : "无");

            // 1. 创建测评记录
            UserAssessment assessment = new UserAssessment();
            assessment.setUser_id(userId);
            assessment.setAssessment_type("AI_DIALOGUE");
            assessment.setStart_time(new Date());
            assessment.setAssessment_status("UNFINISHED");
            assessment.setDevice_type(deviceType);
            assessment.setIp_address(ipAddress);
            assessment.setCreate_by("SYSTEM");

            int addResult = assessmentMapper.addUserassessment(assessment);
            if (addResult <= 0) {
                return Result.error("创建测评记录失败");
            }

            // 2. 生成会话ID
            Long assessmentId = assessment.getId();
            String sessionId = "ai_session_" + System.currentTimeMillis() + "_" + assessmentId;

            // 3. 创建AI测评详情记录（保存初测结果）
            AiAssessmentDetail detail = new AiAssessmentDetail();
            detail.setAssessment_id(assessmentId);
            detail.setSession_id(sessionId);
            detail.setAi_model("glm-4");
            detail.setToken_usage(0);
            detail.setCreated_at(new Date());
            
            // 保存初测结果到dialogue_history字段
            if (quickResult != null && !quickResult.isEmpty()) {
                detail.setDialogue_history(String.format("{\"quick_result\": %s, \"messages\": []}", quickResult));
                log.info("保存初测结果到测评详情");
            } else {
                detail.setDialogue_history("{\"messages\": []}");
            }

            aiAssessmentMapper.addAiAssessmentDetail(detail);

            // 4. 调用AI生成第一个问题（根据初测结果）
            String firstQuestion;
            String questionDimension;
            
            if (quickResult != null && !quickResult.isEmpty()) {
                // 有初测结果，生成针对性问题
                firstQuestion = aiAssessmentAIService.generateFirstQuestionWithContext(quickResult);
                questionDimension = extractCareerTypeFromQuickResult(quickResult);
                log.info("根据初测结果生成第一个问题，职业倾向: {}", questionDimension);
            } else {
                // 无初测结果，生成通用问题
                firstQuestion = aiAssessmentAIService.generateFirstQuestion();
                questionDimension = "职业兴趣倾向";
                log.info("无初测结果，生成通用第一个问题");
            }
            firstQuestion = stripDuplicateWelcomeFromAiText(firstQuestion);

            // 5. 保存第一个问题
            AiQaRecord firstQa = new AiQaRecord();
            firstQa.setAssessment_id(assessmentId);
            firstQa.setQuestion_sequence(1);
            firstQa.setAi_question(firstQuestion);
            firstQa.setQuestion_dimension(questionDimension);
            firstQa.setCreated_at(new Date());

            aiAssessmentMapper.addAiQaRecord(firstQa);

            // 6. 返回数据
            Map<String, Object> data = new HashMap<>();
            data.put("session_id", sessionId);
            data.put("assessment_id", assessmentId);
            
            // 根据是否有初测结果，返回不同的欢迎消息（求职方向以档案目标岗位为准，初测仅作软实力参考）
            if (quickResult != null && !quickResult.isEmpty()) {
                String targetJob = readQuickResultStringField(quickResult, "targetCareer");
                String softPotential = readQuickResultStringField(quickResult, "quickPotentialCareerTrack");
                if (!targetJob.isEmpty()) {
                    data.put("welcome_message", String.format(
                            "👋 欢迎继续深度测评！你在档案中的目标岗位是「%s」。初测反映的潜能倾向为「%s」（用于软实力情境题，不替代求职方向）。接下来约 5～8 个情境问题（随回答质量动态结束），结合 COMET 维度形成可解释的能力画像。",
                            targetJob,
                            softPotential.isEmpty() ? "—" : softPotential));
                } else {
                    String careerType = extractCareerTypeFromQuickResult(quickResult);
                    data.put("welcome_message", String.format(
                            "👋 欢迎继续深度测评！初测潜能倾向为「%s」。尚未检测到档案中的目标岗位，建议先在「个人能力画像」填写意向岗位以便匹配对齐。接下来约 5～8 个情境问题（随回答质量动态结束）。",
                            careerType));
                }
            } else {
                data.put("welcome_message", "👋 欢迎开始AI深度对话测评！我是你的AI职业顾问，接下来约 5～8 个情境问题（动态结束），为你生成可解释的职业发展建议。");
            }
            
            data.put("first_question", firstQuestion);
            data.put("total_questions", 5);
            data.put("answered_count", 0);
            data.put("progress", 0);
            data.put("has_quick_result", quickResult != null && !quickResult.isEmpty());

            log.info("AI测评初始化成功，测评ID: {}, 会话ID: {}", assessmentId, sessionId);
            try {
                if (userCareerTimelineService != null) {
                    userCareerTimelineService.onAiAssessmentInit(userId, assessmentId, sessionId);
                }
            } catch (Exception ex) {
                log.warn("职业快照：测评初始化事件写入失败 userId={}", userId, ex);
            }
            return Result.ok(data);

        } catch (Exception e) {
            log.error("初始化AI测评失败", e);
            return Result.error("初始化失败: " + e.getMessage());
        }
    }
    
    /**
     * 大模型偶发把与 init 相同的欢迎语写进题目；前端已单独展示 welcome_message，此处去掉重复开场避免「循环套话」观感。
     */
    private String stripDuplicateWelcomeFromAiText(String text) {
        if (text == null || text.isBlank()) {
            return text;
        }
        String s = text.trim();
        boolean changed = false;
        while (true) {
            if (s.startsWith("👋 欢迎继续深度测评") || s.startsWith("👋 欢迎开始AI深度")) {
                changed = true;
                int nl = s.indexOf('\n');
                if (nl < 0) {
                    return text;
                }
                s = s.substring(nl + 1).trim();
                continue;
            }
            break;
        }
        return (changed && !s.isEmpty()) ? s : text;
    }

    /** personality_trait 中易残留「综合发展相关岗位」等占位，不应挡住 comprehensive_analysis / Node 中的真实意向 */
    private boolean isWeakPlaceholderTargetCareer(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return true;
        }
        String t = raw.trim();
        return t.contains("综合发展") || "待补充".equals(t) || "不限".equals(t) || "暂无".equals(t);
    }

    /**
     * 统一解析「用户明确意向岗位」：trait 字段名不一致、JSON 截断或仅有 comprehensive_analysis 时需多层兜底。
     */
    private String resolvePinnedTargetCareer(Integer userId) {
        if (userId == null) {
            return null;
        }
        try {
            UserPortrait p = userMapper.getPortraitByUserId(userId);
            if (p == null) {
                return null;
            }
            String fromTrait = extractTargetCareerFromTraitJson(p.getPersonality_trait());
            String fromCa = extractTargetCareerFromComprehensiveAnalysis(p.getComprehensive_analysis());
            if (fromTrait != null && !fromTrait.isEmpty() && !isWeakPlaceholderTargetCareer(fromTrait)) {
                return fromTrait;
            }
            if (fromCa != null && !fromCa.isEmpty() && !isWeakPlaceholderTargetCareer(fromCa)) {
                return fromCa;
            }
            Map<String, Object> ctx = basicProfileGraphService.buildAssessmentContext(userId);
            if (ctx != null && ctx.get("targetCareer") != null) {
                String s = String.valueOf(ctx.get("targetCareer")).trim();
                if (!s.isEmpty() && !isWeakPlaceholderTargetCareer(s)) {
                    return s;
                }
            }
            if (fromTrait != null && !fromTrait.isEmpty()) {
                return fromTrait;
            }
            if (fromCa != null && !fromCa.isEmpty()) {
                return fromCa;
            }
            if (ctx != null && ctx.get("targetCareer") != null) {
                String s = String.valueOf(ctx.get("targetCareer")).trim();
                if (!s.isEmpty()) {
                    return s;
                }
            }
        } catch (Exception e) {
            log.warn("resolvePinnedTargetCareer failed userId={}", userId, e);
        }
        return null;
    }

    private String extractTargetCareerFromTraitJson(String personalityTrait) {
        if (personalityTrait == null || !personalityTrait.trim().startsWith("{")) {
            return null;
        }
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> m = objectMapper.readValue(personalityTrait.trim(), Map.class);
            String a = m.get("targetCareer") != null ? String.valueOf(m.get("targetCareer")).trim() : "";
            String b = m.get("target_career") != null ? String.valueOf(m.get("target_career")).trim() : "";
            String pick = !a.isEmpty() ? a : b;
            return pick.isEmpty() ? null : pick;
        } catch (Exception e) {
            log.debug("extractTargetCareerFromTraitJson parse skip: {}", e.getMessage());
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private String extractTargetCareerFromComprehensiveAnalysis(String comprehensiveAnalysis) {
        if (comprehensiveAnalysis == null || !comprehensiveAnalysis.trim().startsWith("{")) {
            return null;
        }
        try {
            Map<String, Object> root = objectMapper.readValue(comprehensiveAnalysis.trim(), Map.class);
            Object ip = root.get("initialPortrait");
            if (ip instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> ipm = (Map<String, Object>) ip;
                Object bi = ipm.get("basicInfo");
                if (bi instanceof Map) {
                    Object tc = ((Map<String, Object>) bi).get("targetCareer");
                    if (tc != null) {
                        String s = String.valueOf(tc).trim();
                        if (!s.isEmpty()) {
                            return s;
                        }
                    }
                }
                Object tcTop = ipm.get("targetCareer");
                if (tcTop != null) {
                    String s = String.valueOf(tcTop).trim();
                    if (!s.isEmpty()) {
                        return s;
                    }
                }
            }
        } catch (Exception e) {
            log.debug("extractTargetCareerFromComprehensiveAnalysis skip: {}", e.getMessage());
        }
        return null;
    }

    /** 是否与画像目标岗位指向同一意向（避免「算法工程师」与「算法工程师（ML）」重复两条） */
    private boolean careersApproximatelyEqual(String pinned, String candidate) {
        if (pinned == null || candidate == null) {
            return false;
        }
        String p = normalizeCareerTitle(pinned);
        String c = normalizeCareerTitle(candidate);
        if (p.isEmpty() || c.isEmpty()) {
            return false;
        }
        if (p.equals(c)) {
            return true;
        }
        if (p.length() >= 4 && (c.startsWith(p) || c.contains(p))) {
            return true;
        }
        return c.length() >= 4 && (p.startsWith(c) || p.contains(c));
    }

    private String normalizeCareerTitle(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().replaceFirst("[（(].*$", "").trim();
    }

    /**
     * 将用户在画像中设定的目标职业置顶为「优先推荐」，避免完全被 AI 报告里的泛化职位覆盖。
     */
    private List<Map<String, String>> mergeTargetCareerIntoRecommendations(Integer userId,
                                                                           List<Map<String, String>> aiCareers,
                                                                           Object radarScores) {
        if (aiCareers == null) {
            aiCareers = new ArrayList<>();
        }
        String target = resolvePinnedTargetCareer(userId);
        if (target == null || target.isEmpty()) {
            return aiCareers;
        }
        List<Map<String, String>> out = new ArrayList<>();
        Map<String, String> pin = new LinkedHashMap<>();
        pin.put("职业", target);
        String ct = AhpCareerHelper.inferCareerType(target);
        double[] cometFive = AhpCareerHelper.convertCometToAhpScores(radarScores);
        double[] resumeFive = null;
        try {
            UserPortrait rp = userMapper.getPortraitByUserId(userId);
            resumeFive = AhpCareerHelper.tryExtractResumeAhpFiveFromUserPortrait(rp);
        } catch (Exception ignore) { /* 无画像则仅用测评 */ }
        double[] mergedFive = AhpCareerHelper.mergeAhpVectors(cometFive, resumeFive, AhpCareerHelper.RESUME_MERGE_WEIGHT_WITH_COMET);
        BigDecimal ahp = AhpCareerHelper.calcAhpScore(ct, mergedFive);
        pin.put("匹配度", ahp.stripTrailingZeros().toPlainString() + "%");
        pin.put("匹配指标", "画像目标职业,COMET综合");
        pin.put("依据摘要", "用户档案目标岗位（trait 或简历建像 comprehensive_analysis）");
        pin.put("理由", "您在个人画像/简历建像中填写的目标职业，系统已固定为优先推荐；以下为算法生成的参考职位。");
        out.add(pin);
        for (Map<String, String> c : aiCareers) {
            if (c == null) continue;
            String name = c.get("职业");
            if (name != null && careersApproximatelyEqual(target, name.trim())) {
                continue;
            }
            out.add(c);
        }
        return out;
    }

    /**
     * 深度测评后合并写入 personality_trait：保留初测/画像 JSON（含 targetCareer），并写入 cometPersonality。
     */
    private String buildMergedPersonalityTraitJson(UserPortrait existing, Object personalityObj) {
        Map<String, Object> merged = new LinkedHashMap<>();
        try {
            if (existing != null && existing.getPersonality_trait() != null) {
                String pt = existing.getPersonality_trait().trim();
                if (pt.startsWith("{")) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> old = objectMapper.readValue(pt, Map.class);
                    merged.putAll(old);
                }
            }
            if (personalityObj instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> pa = new LinkedHashMap<>((Map<String, Object>) personalityObj);
                merged.put("cometPersonality", pa);
                String top3 = pa.entrySet().stream()
                        .filter(e -> e.getValue() instanceof Number)
                        .sorted((a, b) -> Double.compare(
                                ((Number) b.getValue()).doubleValue(),
                                ((Number) a.getValue()).doubleValue()))
                        .limit(3)
                        .map(Map.Entry::getKey)
                        .reduce((a, b) -> a + ", " + b)
                        .orElse("");
                if (!top3.isEmpty()) {
                    merged.put("cometPersonalityTop3", top3);
                }
            }
            if (merged.isEmpty()) {
                return null;
            }
            return objectMapper.writeValueAsString(merged);
        } catch (Exception e) {
            log.warn("合并 personality_trait JSON 失败", e);
            return null;
        }
    }

    private String readQuickResultStringField(String quickResult, String field) {
        if (quickResult == null || quickResult.trim().isEmpty()) {
            return "";
        }
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> map = objectMapper.readValue(quickResult, Map.class);
            Object v = map.get(field);
            if (v == null) {
                return "";
            }
            String s = String.valueOf(v).trim();
            return "null".equalsIgnoreCase(s) ? "" : s;
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * 从初测结果中提取职业类型
     */
    private String extractCareerTypeFromQuickResult(String quickResult) {
        try {
            if (quickResult != null && !quickResult.trim().isEmpty()) {
                Map<String, Object> map = objectMapper.readValue(quickResult, Map.class);
                Object ct = map.get("careerType");
                if (ct != null && !String.valueOf(ct).trim().isEmpty()) {
                    return String.valueOf(ct).trim();
                }
                Object qct = map.get("quickCareerType");
                if (qct != null && !String.valueOf(qct).trim().isEmpty()) {
                    return String.valueOf(qct).trim();
                }
            }
            return "综合发展";
        } catch (Exception e) {
            log.warn("解析初测结果失败", e);
            return "综合发展";
        }
    }

    /**
     * 将初步画像上下文并入 quickResult，供 AI 生成更精准深度问题
     */
    private String enrichQuickResultFromInitialPortrait(Integer userId, String quickResult) {
        try {
            Map<String, Object> merged = new LinkedHashMap<>();
            if (quickResult != null && !quickResult.trim().isEmpty()) {
                try {
                    merged.putAll(objectMapper.readValue(quickResult, Map.class));
                } catch (Exception ignored) {
                    merged.put("rawQuickResult", quickResult);
                }
            }

            Map<String, Object> context = null;
            try {
                context = basicProfileGraphService.buildAssessmentContext(userId);
            } catch (Exception ignored) {
            }

            if (context == null || context.isEmpty()) {
                return quickResult;
            }

            try {
                User u = userMapper.selectUserAllInfo(userId);
                if (u != null && u.getDetail() != null) {
                    UserDetail d = u.getDetail();
                    String eb = d.getEducation_background();
                    if (eb != null && !eb.trim().isEmpty()) {
                        merged.put("educationBackground", eb.trim());
                    }
                    String ix = d.getInternship_experience();
                    if (ix != null && !ix.trim().isEmpty()) {
                        String t = ix.trim();
                        merged.put("internshipExperience", t.length() > 220 ? t.substring(0, 220) + "…" : t);
                    }
                    String ind = d.getIndustry_preference();
                    if (ind != null && !ind.trim().isEmpty()) {
                        merged.put("industryPreference", ind.trim());
                    }
                }
            } catch (Exception ex) {
                log.debug("并入用户详情到 quickResult 跳过: {}", ex.getMessage());
            }

            /*
             * 求职方向：仅以简历建像/个人能力画像中的 targetCareer 为准。
             * 初测 careerType（八类潜能赛道）只作软实力情境参考，写入 quickPotentialCareerTrack，不得覆盖用户填写的目标岗位。
             */
            Object potentialTrack = merged.get("careerType");
            merged.put("quickPotentialCareerTrack",
                    potentialTrack != null ? String.valueOf(potentialTrack).trim() : "");

            String ctxTarget = String.valueOf(context.getOrDefault("targetCareer", "")).trim();
            String pinned = resolvePinnedTargetCareer(userId);
            if (pinned != null && !pinned.trim().isEmpty()
                    && (ctxTarget.isEmpty() || isWeakPlaceholderTargetCareer(ctxTarget))) {
                ctxTarget = pinned.trim();
            }
            merged.put("targetCareer", ctxTarget);
            merged.put("major", context.getOrDefault("major", ""));
            merged.put("education", context.getOrDefault("education", ""));
            if (!ctxTarget.isEmpty()) {
                merged.put("careerType", AhpCareerHelper.inferCareerType(ctxTarget));
            } else {
                Object ctxCt = context.get("careerType");
                String fallbackCt = ctxCt != null ? String.valueOf(ctxCt).trim() : "";
                if (fallbackCt.isEmpty() && potentialTrack != null) {
                    fallbackCt = String.valueOf(potentialTrack).trim();
                }
                merged.put("careerType", fallbackCt.isEmpty() ? "综合发展" : fallbackCt);
            }
            merged.put("initialPortrait", context);
            merged.put("source", "initial_profile_enriched");

            // 复评：并入用户最近一次深度测评报告摘要，便于 AI 对比成长与一致性
            try {
                AssessmentReport last = reportMapper.getLatestByUserId(userId);
                if (last != null && last.getAi_interpretation() != null && !last.getAi_interpretation().trim().isEmpty()) {
                    Map<String, Object> la = new LinkedHashMap<>();
                    la.put("reportTitle", last.getReport_title());
                    la.put("overallSummary", last.getAi_interpretation());
                    la.put("careerRecommendation", last.getCareer_recommendation() != null ? last.getCareer_recommendation() : "");
                    la.put("valuesSummary", last.getValues_summary() != null ? last.getValues_summary() : "");
                    merged.put("lastDeepAssessment", la);
                }
            } catch (Exception ex) {
                log.warn("并入上次深度测评摘要失败", ex);
            }

            return objectMapper.writeValueAsString(merged);
        } catch (Exception e) {
            log.warn("融合初步画像到quickResult失败，使用原始quickResult", e);
            return quickResult;
        }
    }

    /** 从测评详情 dialogue_history 中解析 quick_result，保证为合法 JSON 字符串 */
    @SuppressWarnings("unchecked")
    private String quickResultJsonFromDetail(AiAssessmentDetail detail) {
        if (detail == null || detail.getDialogue_history() == null || detail.getDialogue_history().trim().isEmpty()) {
            return "";
        }
        try {
            Map<String, Object> dh = objectMapper.readValue(detail.getDialogue_history(), Map.class);
            Object qr = dh.get("quick_result");
            if (qr == null) {
                return "";
            }
            if (qr instanceof String) {
                return (String) qr;
            }
            return objectMapper.writeValueAsString(qr);
        } catch (Exception e) {
            log.warn("解析 quick_result 失败", e);
            return "";
        }
    }

    @Override
    @Transactional
    public Result submitAnswer(Long assessmentId, String userAnswer) {
        try {
            log.info("提交AI测评答案，测评ID: {}, 答案长度: {}", assessmentId, userAnswer.length());

            // 1. 获取当前会话状态
            AiAssessmentDetail detail = aiAssessmentMapper.getAiDetailByAssessmentId(assessmentId);
            if (detail == null) return Result.error("测评会话不存在");

            // 2. 获取所有历史问答
            List<AiQaRecord> qaRecords = aiAssessmentMapper.getQaRecordsByAssessmentId(assessmentId);
            int currentSequence = qaRecords.size();
            if (currentSequence == 0) return Result.error("请先获取第一个问题");

            // 3. 更新最新一题的用户答案
            AiQaRecord latestQa = qaRecords.get(qaRecords.size() - 1);
            aiAssessmentMapper.updateUserAnswer(assessmentId, latestQa.getQuestion_sequence(), userAnswer);
            latestQa.setUser_answer(userAnswer);

            // 4. 解析会话状态
            Map<String, Object> sessionState = parseSessionState(detail.getSession_state());

            // 5. 构建历史JSON，调用AI智能出题（同时对上题打分）
            String historyJson = buildHistoryJson(qaRecords);
            String sessionStateJson = objectMapper.writeValueAsString(sessionState);
            String portraitBlock = aiAssessmentAIService.buildPortraitContextBlock(quickResultJsonFromDetail(detail));
            Map<String, Object> aiResult = aiAssessmentAIService.generateSmartQuestion(
                    historyJson, sessionStateJson, currentSequence + 1, portraitBlock);

            // 6. 保存上一题AI评分
            String dimScoresJson = objectMapper.writeValueAsString(aiResult.get("dimension_scores"));
            String aiEvaluation = (String) aiResult.getOrDefault("evaluation", "");
            aiAssessmentMapper.updateQaEvaluation(assessmentId, latestQa.getQuestion_sequence(),
                    dimScoresJson, aiEvaluation);

            // 7. 累积8维得分到会话状态
            updateSessionState(sessionState, aiResult, currentSequence);
            aiAssessmentMapper.updateSessionState(assessmentId, objectMapper.writeValueAsString(sessionState));

            // 8. 判断是否结束（最少5题，最多15题，维度稳定时结束）
            boolean shouldEnd = Boolean.TRUE.equals(aiResult.get("should_end"));
            if (currentSequence < 5) shouldEnd = false;
            if (currentSequence >= 10) shouldEnd = true;

            Map<String, Object> data = new HashMap<>();
            data.put("answered_count", currentSequence);  // 已答完的题数（含本题）
            data.put("progress", calculateProgress(sessionState));
            data.put("ai_evaluation", aiEvaluation);
            data.put("current_scores", buildCurrentScoreSummary(sessionState));
            data.put("comet_level", aiResult.getOrDefault("comet_level", "评估中"));
            data.put("weak_dimensions", sessionState.get("weak_dimensions"));
            data.put("contradiction_flag", Boolean.TRUE.equals(aiResult.get("contradiction_flag")));
            Object cn = aiResult.get("contradiction_note");
            data.put("contradiction_note", cn != null ? String.valueOf(cn) : "");

            if (shouldEnd) {
                updateAssessmentStatus(assessmentId, "COMPLETED");
                data.put("is_completed", true);
                data.put("message", "测评完成！正在生成专业报告...");
                data.put("end_reason", aiResult.getOrDefault("end_reason", "各维度评估已趋于稳定"));
                log.info("AI动态测评完成，测评ID: {}, 共{}题", assessmentId, currentSequence);
            } else {
                // 保存下一题
                Object nqObj = aiResult.get("next_question");
                String rawNext = nqObj instanceof String ? (String) nqObj : null;
                if (rawNext == null || rawNext.isBlank()) {
                    rawNext = aiAssessmentAIService.generateFirstQuestion();
                }
                String nextQuestion = stripDuplicateWelcomeFromAiText(rawNext);
                String targetDimension = (String) aiResult.getOrDefault("target_dimension", "综合能力");
                int difficulty = ((Number) aiResult.getOrDefault("difficulty", 2)).intValue();

                AiQaRecord nextQa = new AiQaRecord();
                nextQa.setAssessment_id(assessmentId);
                nextQa.setQuestion_sequence(currentSequence + 1);
                nextQa.setAi_question(nextQuestion);
                nextQa.setQuestion_dimension(targetDimension);
                nextQa.setDifficulty_level(difficulty);
                nextQa.setCreated_at(new Date());
                aiAssessmentMapper.addAiQaRecord(nextQa);

                // 更新question_count
                sessionState.put("question_count", currentSequence + 1);
                aiAssessmentMapper.updateSessionState(assessmentId, objectMapper.writeValueAsString(sessionState));

                data.put("is_completed", false);
                data.put("next_question", nextQuestion);
                data.put("target_dimension", targetDimension);
                data.put("difficulty", difficulty);
                log.info("生成第{}题，维度: {}，难度: {}", currentSequence + 1, targetDimension, difficulty);
            }
            return Result.ok(data);

        } catch (Exception e) {
            log.error("提交答案失败", e);
            return Result.error("提交失败: " + e.getMessage());
        }
    }

    /** 解析会话状态JSON，不存在则初始化 */
    @SuppressWarnings("unchecked")
    private Map<String, Object> parseSessionState(String json) {
        try {
            if (json != null && !json.isEmpty())
                return objectMapper.readValue(json, Map.class);
        } catch (Exception e) { log.warn("解析会话状态失败，重新初始化", e); }
        Map<String, Object> state = new HashMap<>();
        Map<String, List<Integer>> dimScores = new LinkedHashMap<>();
        for (String d : new String[]{"直观性展示","功能性","使用价值导向","经济性",
                "工作过程导向","社会接受度","环保性","创造性"})
            dimScores.put(d, new ArrayList<>());
        state.put("dimension_scores", dimScores);
        state.put("covered_dimensions", new ArrayList<String>());
        state.put("weak_dimensions", new ArrayList<String>());
        state.put("current_difficulty", 1);
        state.put("question_count", 0);
        state.put("comet_level", "评估中");
        return state;
    }

    /** 累积本题8维得分到会话状态 */
    @SuppressWarnings("unchecked")
    private void updateSessionState(Map<String, Object> state, Map<String, Object> aiResult, int qCount) {
        try {
            Map<String, Object> newScores = (Map<String, Object>) aiResult.get("dimension_scores");
            Map<String, List<Integer>> dimScores = (Map<String, List<Integer>>) state.getOrDefault("dimension_scores", new HashMap<>());
            List<String> covered = (List<String>) state.getOrDefault("covered_dimensions", new ArrayList<>());
            List<String> weak = new ArrayList<>();
            if (newScores != null) {
                for (Map.Entry<String, Object> e : newScores.entrySet()) {
                    int score = ((Number) e.getValue()).intValue();
                    if (score > 0) {
                        dimScores.computeIfAbsent(e.getKey(), k -> new ArrayList<>()).add(score);
                        if (!covered.contains(e.getKey())) covered.add(e.getKey());
                    }
                }
            }
            for (Map.Entry<String, List<Integer>> e : dimScores.entrySet()) {
                if (!e.getValue().isEmpty()) {
                    double avg = e.getValue().stream().mapToInt(i -> i).average().orElse(0);
                    if (avg < 60) weak.add(e.getKey());
                }
            }

            // 追踪连续短答案次数（用于梯度引导策略）
            boolean isShortAnswer = Boolean.TRUE.equals(aiResult.get("is_short_answer"));
            int consecutiveShort = ((Number) state.getOrDefault("consecutive_short_answers", 0)).intValue();
            if (isShortAnswer) {
                consecutiveShort++;
            } else {
                consecutiveShort = 0; // 有效回答则重置
            }
            state.put("consecutive_short_answers", consecutiveShort);

            state.put("dimension_scores", dimScores);
            state.put("covered_dimensions", covered);
            state.put("weak_dimensions", weak);
            state.put("question_count", qCount);
            state.put("comet_level", aiResult.getOrDefault("comet_level", "评估中"));
            state.put("current_difficulty", aiResult.getOrDefault("difficulty", 2));
        } catch (Exception e) { log.error("更新会话状态失败", e); }
    }

    /** 构建历史问答JSON */
    private String buildHistoryJson(List<AiQaRecord> records) {
        try {
            List<Map<String, Object>> history = new ArrayList<>();
            for (AiQaRecord r : records) {
                if (r.getAi_question() == null) continue;
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("seq", r.getQuestion_sequence());
                item.put("dimension", r.getQuestion_dimension());
                item.put("difficulty", r.getDifficulty_level());
                item.put("question", r.getAi_question());
                item.put("answer", r.getUser_answer() != null ? r.getUser_answer() : "（待回答）");
                history.add(item);
            }
            return objectMapper.writeValueAsString(history);
        } catch (Exception e) { return "[]"; }
    }

    /** 计算测评进度 */
    @SuppressWarnings("unchecked")
    private int calculateProgress(Map<String, Object> state) {
        List<String> covered = (List<String>) state.getOrDefault("covered_dimensions", new ArrayList<>());
        int dimProgress = (int)(covered.size() * 100.0 / 8);
        int qCount = (Integer) state.getOrDefault("question_count", 0);
        return Math.min(95, Math.max(dimProgress, Math.min(qCount, 5) * 20));
    }

    /** 构建当前各维度平均得分 */
    @SuppressWarnings("unchecked")
    private Map<String, Integer> buildCurrentScoreSummary(Map<String, Object> state) {
        Map<String, List<Integer>> dimScores = (Map<String, List<Integer>>) state.getOrDefault("dimension_scores", new HashMap<>());
        Map<String, Integer> summary = new LinkedHashMap<>();
        for (Map.Entry<String, List<Integer>> e : dimScores.entrySet()) {
            if (!e.getValue().isEmpty())
                summary.put(e.getKey(), (int) e.getValue().stream().mapToInt(i -> i).average().orElse(0));
        }
        return summary;
    }

    private static final String[] COMET_RADAR_KEYS = {
            "直观性展示", "功能性", "使用价值导向", "经济性",
            "工作过程导向", "社会接受度", "环保性", "创造性"
    };

    /** AI 偶发返回非 String；统一为可入库、可展示的文本 */
    private static String coerceReportText(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof String) {
            String trimmed = ((String) raw).trim();
            return trimmed.isEmpty() ? null : trimmed;
        }
        String asStr = String.valueOf(raw).trim();
        return asStr.isEmpty() ? null : asStr;
    }

    /**
     * 合并 COMET 雷达分、能力 summary，并把可解释性元数据写入 skill_score JSON（前端可读）。
     */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> mergeSkillScorePayload(Object radarOrSkill, Object skillAssessmentObj,
                                                              Map<String, Object> reportData) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (radarOrSkill instanceof Map) {
            out.putAll((Map<String, Object>) radarOrSkill);
        }
        if (skillAssessmentObj instanceof Map) {
            Map<String, Object> sa = (Map<String, Object>) skillAssessmentObj;
            Object sum = sa.get("summary");
            String text = coerceReportText(sum);
            if (text != null) {
                out.put("summary", text);
            }
        }
        if (reportData != null) {
            Object src = reportData.get("_report_source");
            if (src != null) {
                out.put("_report_source", String.valueOf(src));
            }
            Object w = reportData.get("_validation_warnings");
            if (w != null) {
                out.put("_validation_warnings", w);
            }
            Object ev = reportData.get("evidence_items");
            if (ev != null) {
                out.put("_evidence_items", ev);
            }
            Object rr = reportData.get("radar_rationale");
            if (rr != null) {
                out.put("_radar_rationale", rr);
            }
        }
        return out;
    }

    /** 大五分数钳制 + 会话雷达与报告差异提示 */
    @SuppressWarnings("unchecked")
    private void applyReportValidationAnnotations(Map<String, Object> reportData,
                                                  Map<String, Object> sessionStateForReport) {
        List<String> warnings = new ArrayList<>();
        Object existing = reportData.get("_validation_warnings");
        if (existing instanceof List) {
            for (Object o : (List<?>) existing) {
                warnings.add(String.valueOf(o));
            }
        }
        try {
            Object pa = reportData.get("personality_analysis");
            if (pa instanceof Map) {
                Map<String, Object> m = (Map<String, Object>) pa;
                for (String k : new String[]{"开放性", "尽责性", "外向性", "宜人性", "神经质"}) {
                    Object v = m.get(k);
                    if (v instanceof Number) {
                        int n = ((Number) v).intValue();
                        m.put(k, Math.max(0, Math.min(100, n)));
                    }
                }
            }
        } catch (Exception e) {
            log.warn("钳制人格分失败", e);
        }
        try {
            Object dimObj = sessionStateForReport.get("dimension_scores");
            Object radarObj = reportData.get("radar_scores");
            if (dimObj instanceof Map && radarObj instanceof Map) {
                Map<String, Object> sess = (Map<String, Object>) dimObj;
                Map<String, Object> radar = (Map<String, Object>) radarObj;
                for (String k : COMET_RADAR_KEYS) {
                    int sAvg = sess.get(k) instanceof Number ? ((Number) sess.get(k)).intValue() : 0;
                    int r = radar.get(k) instanceof Number ? ((Number) radar.get(k)).intValue() : 0;
                    if (sAvg > 0 && r > 0 && Math.abs(sAvg - r) > 28) {
                        warnings.add("维度「" + k + "」会话统计与模型报告分差>28，雷达已按会话纠偏，解读请以会话为准");
                    }
                }
            }
        } catch (Exception e) {
            log.warn("报告校验提示生成失败", e);
        }
        if ("ai_live".equals(String.valueOf(reportData.get("_report_source")))) {
            Object ev = reportData.get("evidence_items");
            int evn = (ev instanceof List) ? ((List<?>) ev).size() : 0;
            if (evn < 2) {
                warnings.add("模型返回的可追溯证据条目较少，可解释性可能偏弱，建议低温重试或缩短对话截断");
            }
        }
        if (!warnings.isEmpty()) {
            reportData.put("_validation_warnings", warnings);
        }
    }

    /**
     * 用会话中真实累计的 8 维均值覆盖模型误填的 0 分，避免画像页大面积「0%」。
     */
    @SuppressWarnings("unchecked")
    private void mergeSessionRadarIntoReport(Map<String, Object> reportData,
                                             Map<String, Object> sessionStateForReport) {
        try {
            Object dimObj = sessionStateForReport.get("dimension_scores");
            if (!(dimObj instanceof Map)) {
                return;
            }
            Map<String, Object> sessionAvg = (Map<String, Object>) dimObj;
            if (sessionAvg.isEmpty()) {
                return;
            }

            Map<String, Object> radar = new LinkedHashMap<>();
            Object existing = reportData.get("radar_scores");
            if (existing instanceof Map) {
                radar.putAll((Map<String, Object>) existing);
            }
            for (String k : COMET_RADAR_KEYS) {
                Object sv = sessionAvg.get(k);
                int s = sv instanceof Number ? ((Number) sv).intValue() : 0;
                Object rv = radar.get(k);
                int r = rv instanceof Number ? ((Number) rv).intValue() : 0;
                if (s > 0 && (r == 0 || r < Math.max(15, s / 2))) {
                    radar.put(k, s);
                }
            }
            reportData.put("radar_scores", radar);

            Object skillObj = reportData.get("skill_assessment");
            if (skillObj instanceof Map) {
                Map<String, Object> sa = (Map<String, Object>) skillObj;
                for (String k : COMET_RADAR_KEYS) {
                    if (radar.containsKey(k) && radar.get(k) instanceof Number) {
                        sa.put(k, radar.get(k));
                    }
                }
                reportData.put("skill_assessment", sa);
            }
        } catch (Exception e) {
            log.warn("mergeSessionRadarIntoReport 失败", e);
        }
    }

    /**
     * 旧版 COMET 报告 JSON 不含大五/霍兰德时补齐占位，避免前端雷达与兴趣图为空。
     */
    @SuppressWarnings("unchecked")
    private void ensurePersonalityAndCareerInterests(Map<String, Object> reportData) {
        try {
            Object pa = reportData.get("personality_analysis");
            if (!(pa instanceof Map) || ((Map<?, ?>) pa).isEmpty()) {
                Map<String, Object> stub = new LinkedHashMap<>();
                stub.put("开放性", 55);
                stub.put("尽责性", 58);
                stub.put("外向性", 52);
                stub.put("宜人性", 60);
                stub.put("神经质", 48);
                stub.put("summary",
                        "本次测评以职业能力（COMET）为主；大五人格为基于对话风格的粗估，仅供参考，精准结果建议配合标准化人格量表。");
                Map<String, String> pdr = new LinkedHashMap<>();
                for (String d : new String[]{"开放性", "尽责性", "外向性", "宜人性", "神经质"}) {
                    pdr.put(d, "模型未返回分维依据，此为系统补齐占位");
                }
                stub.put("per_dimension_rationale", pdr);
                reportData.put("personality_analysis", stub);
            } else if (pa instanceof Map && ((Map<?, ?>) pa).get("per_dimension_rationale") == null) {
                Map<String, Object> m = (Map<String, Object>) pa;
                Map<String, String> pdr = new LinkedHashMap<>();
                for (String d : new String[]{"开放性", "尽责性", "外向性", "宜人性", "神经质"}) {
                    pdr.put(d, "模型未返回该维依据，建议查看总述 summary");
                }
                m.put("per_dimension_rationale", pdr);
            }
            Object ci = reportData.get("career_interests");
            if (!(ci instanceof Map) || ((Map<?, ?>) ci).isEmpty()) {
                Map<String, Object> holland = new LinkedHashMap<>();
                holland.put("现实型(R)", 50);
                holland.put("研究型(I)", 55);
                holland.put("艺术型(A)", 48);
                holland.put("社会型(S)", 52);
                holland.put("企业型(E)", 50);
                holland.put("常规型(C)", 50);
                holland.put("summary", "霍兰德兴趣为基于对话与职业表述的粗估，建议结合快速测评与实习体验验证。");
                reportData.put("career_interests", holland);
            }
        } catch (Exception e) {
            log.warn("ensurePersonalityAndCareerInterests 失败", e);
        }
    }

    @Override
    @Transactional
    public Result generateReport(Long assessmentId) {
        try {
            log.info("生成AI测评报告，测评ID: {}", assessmentId);

            // 1. 获取测评记录、问答记录和会话状态
            UserAssessment assessment = getAssessmentById(assessmentId);
            if (assessment == null) return Result.error("测评记录不存在");

            List<AiQaRecord> qaRecords = aiAssessmentMapper.getQaRecordsByAssessmentId(assessmentId);
            AiAssessmentDetail detail = aiAssessmentMapper.getAiDetailByAssessmentId(assessmentId);

            // 2. 获取会话状态（含8维累计得分）
            Map<String, Object> sessionState = parseSessionState(
                    detail != null ? detail.getSession_state() : null);

            // 2.1 将8维得分列表转换为平均值，方便AI直接使用
            Map<String, Object> sessionStateForReport = new HashMap<>(sessionState);
            try {
                @SuppressWarnings("unchecked")
                Map<String, Object> rawDimScores = (Map<String, Object>) sessionState.get("dimension_scores");
                if (rawDimScores != null) {
                    Map<String, Integer> avgScores = new LinkedHashMap<>();
                    for (Map.Entry<String, Object> e : rawDimScores.entrySet()) {
                        if (e.getValue() instanceof List) {
                            @SuppressWarnings("unchecked")
                            List<Number> scoreList = (List<Number>) e.getValue();
                            if (!scoreList.isEmpty()) {
                                int avg = (int) scoreList.stream().mapToInt(Number::intValue).average().orElse(0);
                                avgScores.put(e.getKey(), avg);
                            } else {
                                avgScores.put(e.getKey(), 0);
                            }
                        } else if (e.getValue() instanceof Number) {
                            avgScores.put(e.getKey(), ((Number) e.getValue()).intValue());
                        } else {
                            avgScores.put(e.getKey(), 0);
                        }
                    }
                    sessionStateForReport.put("dimension_scores", avgScores);
                    log.info("8维平均得分: {}", avgScores);
                }
            } catch (Exception e) { log.warn("转换8维得分失败", e); }
            String sessionStateJson = objectMapper.writeValueAsString(sessionStateForReport);

            // 3. 获取初测结果（对象形式安全序列化为 JSON，避免 Map#toString 破坏结构）
            String quickResult = quickResultJsonFromDetail(detail);

            // 4. 构建历史JSON
            String historyJson = buildHistoryJson(qaRecords);

            // 5. 调用AI生成最终报告（传入完整历史+8维累计得分+初测结果）
            Map<String, Object> reportData = aiAssessmentAIService.generateFinalReport(
                    historyJson, sessionStateJson, quickResult);

            mergeSessionRadarIntoReport(reportData, sessionStateForReport);
            ensurePersonalityAndCareerInterests(reportData);
            applyReportValidationAnnotations(reportData, sessionStateForReport);

            // 6. 保存报告
            AssessmentReport report = new AssessmentReport();
            report.setAssessment_id(assessmentId);
            report.setUser_id(assessment.getUser_id());
            String rsrc = String.valueOf(reportData.getOrDefault("_report_source", ""));
            boolean fallback = "fallback_mock".equals(rsrc) || "fallback_partial".equals(rsrc);
            report.setReport_title((fallback ? "【占位·非实时AI】" : "") + "AI深度对话测评报告 - " +
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
            report.setReport_generate_time(new Date());
            report.setDownload_count(0);

            report.setAi_interpretation(coerceReportText(reportData.get("overall_summary")));
            report.setValues_summary(coerceReportText(reportData.get("values_summary")));
            report.setPersonality_score(objectMapper.writeValueAsString(reportData.get("personality_analysis")));
            report.setInterest_score(objectMapper.writeValueAsString(reportData.get("career_interests")));
            // skill_score：以 radar 数值为主，并保留模型生成的 skill_assessment.summary（供画像「能力特征」解读）
            Object radarScores = reportData.containsKey("radar_scores")
                    ? reportData.get("radar_scores") : reportData.get("skill_assessment");
            report.setSkill_score(objectMapper.writeValueAsString(
                    mergeSkillScorePayload(radarScores, reportData.get("skill_assessment"), reportData)));

            @SuppressWarnings("unchecked")
            List<Map<String, String>> rawCareers = (List<Map<String, String>>) reportData.get("career_recommendations");
            List<Map<String, String>> careers = mergeTargetCareerIntoRecommendations(
                    assessment.getUser_id(),
                    rawCareers == null ? new ArrayList<>() : new ArrayList<>(rawCareers),
                    radarScores);

            StringBuilder careerText = new StringBuilder();
            for (Map<String, String> career : careers) {
                if (career == null) continue;
                String name = career.get("职业");
                if (name == null) continue;
                careerText.append(name)
                        .append("（匹配度").append(career.get("匹配度") != null ? career.get("匹配度") : "—").append("）：")
                        .append(career.get("理由") != null ? career.get("理由") : "").append("\n");
            }
            report.setCareer_recommendation(careerText.toString());
            reportMapper.addAssessmentReport(report);

            // 7. 自动生成职业匹配记录（AHP增强版）
            try {
                if (!careers.isEmpty()) {
                    createCareerMatchFromReport(assessment.getUser_id(), assessmentId, careers, radarScores, reportData);
                }
            } catch (Exception e) { log.error("自动生成职业匹配记录失败", e); }

            // 7.5 更新用户画像表（合并 JSON，保留 targetCareer/初测等字段）
            try {
                UserPortrait portrait = new UserPortrait();
                portrait.setUser_id(assessment.getUser_id());
                Object personalityObj = reportData.get("personality_analysis");
                UserPortrait existingPortrait = userMapper.getPortraitByUserId(assessment.getUser_id());
                String mergedTraitJson = buildMergedPersonalityTraitJson(existingPortrait, personalityObj);
                if (mergedTraitJson != null) {
                    portrait.setPersonality_trait(mergedTraitJson);
                }
                String summary = coerceReportText(reportData.get("overall_summary"));
                if (summary != null && !summary.isEmpty()) {
                    portrait.setDevelopment_suggestion(summary.length() > 300 ? summary.substring(0, 300) : summary);
                    portrait.setComprehensive_analysis(summary);
                }
                if (radarScores instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> rs = (Map<String, Object>) radarScores;
                    double avg = rs.values().stream()
                            .mapToDouble(v -> ((Number) v).doubleValue()).average().orElse(0);
                    portrait.setAbility_score((int) avg);
                }
                if (existingPortrait != null) {
                    userMapper.updateUserPortrait(portrait);
                } else {
                    userMapper.addUserPortrait(portrait);
                }
                log.info("用户画像已更新，userId: {}", assessment.getUser_id());
            } catch (Exception e) { log.error("更新用户画像失败", e); }

            // 7.6 深度测评结果写回 Neo4j，形成深度画像
            try {
                persistDeepPortraitToNeo4j(assessment.getUser_id(), reportData, radarScores, careers);
            } catch (Exception e) {
                log.error("写回Neo4j深度画像失败", e);
            }

            // 8. 更新测评记录（标记已完成并关联报告，避免长期「进行中」）
            if (assessment.getId() == null) {
                log.error("测评主键为空，跳过 updateUserassessment，避免整事务因 SQL 失败回滚（报告/画像已写库风险）");
            } else {
                assessment.setAssessment_report_id(report.getReport_id());
                assessment.setAssessment_status("COMPLETED");
                assessment.setEnd_time(new Date());
                assessmentMapper.updateUserassessment(assessment);
            }

            // 9. 返回结果（含8维雷达图和成长轨迹）
            Map<String, Object> data = new HashMap<>();
            data.put("report_id", report.getReport_id());
            data.put("report_title", report.getReport_title());
            data.put("report_content", reportData);
            data.put("radar_scores", radarScores);          // 8维能力雷达图
            data.put("comet_level", reportData.get("comet_level"));  // 能力层次
            data.put("growth_trajectory", reportData.get("growth_trajectory")); // 成长轨迹
            data.put("session_summary", buildCurrentScoreSummary(sessionState)); // 过程得分
            data.put("generate_time", report.getReport_generate_time());

            // 10. 自动触发统一引擎（测评完成场景）
            try {
                triggerUnifiedEngineAfterAssessment(assessment.getUser_id(), careers, radarScores, reportData);
            } catch (Exception e) {
                log.warn("测评后自动触发统一引擎失败，不影响主流程", e);
            }

            try {
                if (userCareerTimelineService != null) {
                    Map<String, Object> summary = new LinkedHashMap<>();
                    summary.put("comet_level", reportData.get("comet_level"));
                    summary.put("overall_summary", reportData.get("overall_summary"));
                    summary.put("career_recommendations", reportData.get("career_recommendations"));
                    summary.put("report_title", report.getReport_title());
                    userCareerTimelineService.onAiAssessmentReport(
                            assessment.getUser_id(), assessmentId, report.getReport_id(), summary);
                }
            } catch (Exception ex) {
                log.warn("职业快照：测评报告事件写入失败 userId={}", assessment.getUser_id(), ex);
            }

            log.info("AI报告生成成功，报告ID: {}, COMET层次: {}", report.getReport_id(), reportData.get("comet_level"));
            return Result.ok(data);

        } catch (Exception e) {
            log.error("生成报告失败", e);
            return Result.error("生成报告失败: " + e.getMessage());
        }
    }

    @Override
    public Result getAiAssessmentHistory(Integer userId) {
        try {
            log.info("获取AI测评历史，用户ID: {}", userId);

            // 1. 获取用户的AI测评记录
            List<UserAssessment> assessments = assessmentMapper.getAiAssessmentsByUserId(userId);

            // 如果新方法还没实现，先用老方法过滤
            if (assessments == null || assessments.isEmpty()) {
                List<UserAssessment> allAssessments = assessmentMapper.getAllUserassessment();
                assessments = new ArrayList<>();
                for (UserAssessment assessment : allAssessments) {
                    if (assessment.getUser_id() != null &&
                            assessment.getUser_id().equals(userId) &&
                            "AI_DIALOGUE".equals(assessment.getAssessment_type())) {
                        assessments.add(assessment);
                    }
                }
            }

            List<Map<String, Object>> aiAssessments = new ArrayList<>();

            // 2. 组装数据
            for (UserAssessment assessment : assessments) {
                Map<String, Object> assessmentData = new HashMap<>();

                // 基础信息
                assessmentData.put("assessment_id", assessment.getId());
                assessmentData.put("assessment_type", assessment.getAssessment_type());
                assessmentData.put("assessment_status", assessment.getAssessment_status());
                assessmentData.put("start_time", assessment.getStart_time());
                assessmentData.put("end_time", assessment.getEnd_time());
                assessmentData.put("device_type", assessment.getDevice_type());
                assessmentData.put("create_time", assessment.getCreate_time());

                // 进度信息
                assessmentData.put("progress", getProgress(assessment));

                // 如果有报告，获取报告信息
                if (assessment.getAssessment_report_id() != null) {
                    try {
                        AssessmentReport report = reportMapper.getById(assessment.getAssessment_report_id());
                        if (report != null) {
                            Map<String, Object> reportInfo = new HashMap<>();
                            reportInfo.put("report_id", report.getReport_id());
                            reportInfo.put("report_title", report.getReport_title());
                            reportInfo.put("report_generate_time", report.getReport_generate_time());
                            reportInfo.put("download_count", report.getDownload_count());
                            reportInfo.put("user_feedback", report.getUser_feedback());

                            // 简单解析JSON字段
                            reportInfo.put("has_personality_analysis",
                                    report.getPersonality_score() != null && !report.getPersonality_score().isEmpty());
                            reportInfo.put("has_interest_analysis",
                                    report.getInterest_score() != null && !report.getInterest_score().isEmpty());
                            reportInfo.put("has_skills_analysis",
                                    report.getSkill_score() != null && !report.getSkill_score().isEmpty());

                            assessmentData.put("report", reportInfo);
                        }
                    } catch (Exception e) {
                        log.warn("获取报告信息失败，测评ID: {}", assessment.getId(), e);
                    }
                }

                // 如果有会话详情，获取AI信息
                if (assessment.getId() != null) {
                    try {
                        AiAssessmentDetail detail = aiAssessmentMapper.getAiDetailByAssessmentId(assessment.getId());
                        if (detail != null) {
                            Map<String, Object> aiInfo = new HashMap<>();
                            aiInfo.put("session_id", detail.getSession_id());
                            aiInfo.put("ai_model", detail.getAi_model());
                            aiInfo.put("token_usage", detail.getToken_usage());
                            assessmentData.put("ai_info", aiInfo);
                        }
                    } catch (Exception e) {
                        log.warn("获取AI测评详情失败，测评ID: {}", assessment.getId(), e);
                    }
                }

                aiAssessments.add(assessmentData);
            }

            // 3. 按开始时间倒序排序
            aiAssessments.sort((a, b) -> {
                Date dateA = (Date) a.get("start_time");
                Date dateB = (Date) b.get("start_time");
                if (dateA == null || dateB == null) return 0;
                return dateB.compareTo(dateA);
            });

            // 4. 返回结果
            Map<String, Object> result = new HashMap<>();
            result.put("assessments", aiAssessments);
            result.put("total_count", aiAssessments.size());
            result.put("user_id", userId);

            // 统计信息
            long completedCount = aiAssessments.stream()
                    .filter(a -> "COMPLETED".equals(a.get("assessment_status")))
                    .count();
            result.put("completed_count", completedCount);
            result.put("in_progress_count", aiAssessments.size() - completedCount);

            log.info("获取AI测评历史成功，用户ID: {}, 记录数: {}", userId, aiAssessments.size());
            return Result.ok(result);

        } catch (Exception e) {
            log.error("获取AI测评历史失败，用户ID: {}", userId, e);
            return Result.error("获取历史失败: " + e.getMessage());
        }
    }

    @Override
    public Result getSessionState(Long assessmentId) {
        try {
            AiAssessmentDetail detail = aiAssessmentMapper.getAiDetailByAssessmentId(assessmentId);
            if (detail == null) return Result.error("测评会话不存在");

            Map<String, Object> sessionState = parseSessionState(detail.getSession_state());
            List<AiQaRecord> qaRecords = aiAssessmentMapper.getQaRecordsByAssessmentId(assessmentId);

            Map<String, Object> data = new HashMap<>();
            data.put("question_count", qaRecords.size());
            data.put("progress", calculateProgress(sessionState));
            data.put("comet_level", sessionState.getOrDefault("comet_level", "评估中"));
            data.put("current_difficulty", sessionState.getOrDefault("current_difficulty", 1));
            data.put("covered_dimensions", sessionState.getOrDefault("covered_dimensions", new ArrayList<>()));
            data.put("weak_dimensions", sessionState.getOrDefault("weak_dimensions", new ArrayList<>()));
            data.put("current_scores", buildCurrentScoreSummary(sessionState));
            // 当前待回答的问题
            if (!qaRecords.isEmpty()) {
                AiQaRecord latest = qaRecords.get(qaRecords.size() - 1);
                if (latest.getUser_answer() == null) {
                    data.put("current_question", latest.getAi_question());
                    data.put("current_sequence", latest.getQuestion_sequence());
                    data.put("current_dimension", latest.getQuestion_dimension());
                }
            }
            return Result.ok(data);
        } catch (Exception e) {
            log.error("获取会话状态失败", e);
            return Result.error("获取失败: " + e.getMessage());
        }
    }

    private void triggerUnifiedEngineAfterAssessment(Integer userId,
                                                     List<Map<String, String>> careers,
                                                     Object radarScores,
                                                     Map<String, Object> reportData) {
        String careerName = (careers != null && !careers.isEmpty() && careers.get(0) != null)
                ? String.valueOf(careers.get(0).getOrDefault("职业", "后端开发工程师"))
                : "后端开发工程师";

        double[] cometFive = AhpCareerHelper.convertCometToAhpScores(radarScores);
        double[] resumeFive = null;
        try {
            UserPortrait p = userMapper.getPortraitByUserId(userId);
            resumeFive = AhpCareerHelper.tryExtractResumeAhpFiveFromUserPortrait(p);
        } catch (Exception ignore) { /* 可选 */ }
        double[] dimScores = AhpCareerHelper.mergeAhpVectors(cometFive, resumeFive, AhpCareerHelper.RESUME_MERGE_WEIGHT_WITH_COMET);

        StringBuilder textBuilder = new StringBuilder();
        Object summary = reportData.get("overall_summary");
        if (summary != null) textBuilder.append(summary).append("；");
        Object values = reportData.get("values_summary");
        if (values != null) textBuilder.append(values).append("；");
        Object growth = reportData.get("growth_trajectory");
        if (growth != null) textBuilder.append(growth);

        unifiedEngineService.execute(userId, careerName, dimScores, textBuilder.toString(), 8);
    }

    // ==================== 辅助方法 ====================
    
    /**
     * 计算进度
     */
    private int getProgress(UserAssessment assessment) {
        try {
            if (assessment.getCurrent_question() != null && assessment.getTotal_questions() != null) {
                return (int) ((assessment.getCurrent_question() * 100.0) / assessment.getTotal_questions());
            }

            if ("COMPLETED".equals(assessment.getAssessment_status())) {
                return 100;
            } else if ("UNFINISHED".equals(assessment.getAssessment_status())) {
                return 0;
            }
        } catch (Exception e) {
            log.warn("计算进度失败", e);
        }
        return 0;
    }

    /**
     * 更新测评状态
     */
    private void updateAssessmentStatus(Long assessmentId, String status) {
        try {
            UserAssessment assessment = new UserAssessment();
            assessment.setId(assessmentId);
            assessment.setAssessment_status(status);
            assessment.setEnd_time(new Date());
            assessmentMapper.updateUserassessment(assessment);
        } catch (Exception e) {
            log.error("更新测评状态失败", e);
        }
    }

    /**
     * 根据ID获取测评记录（必须用 resultMap 查询，保证 id/user_id 与库列一致）
     */
    private UserAssessment getAssessmentById(Long assessmentId) {
        if (assessmentId == null) {
            return null;
        }
        try {
            return assessmentMapper.selectUserAssessmentById(assessmentId);
        } catch (Exception e) {
            log.error("获取测评记录失败 assessmentId={}", assessmentId, e);
            return null;
        }
    }
    
    /**
     * 根据AI报告生成多条职业匹配记录（每条对应一个推荐岗位），并写入 skill_gap_analysis，
     * 与「对比分析→生成学习计划」链路对齐；用户通过收藏确定目标职业。
     */
    private void createCareerMatchFromReport(Integer userId, Long assessmentId, List<Map<String, String>> careers,
                                            Object radarScores, Map<String, Object> reportData) {
        if (careers == null || careers.isEmpty()) {
            log.warn("职业推荐列表为空，跳过生成职业匹配记录");
            return;
        }
        try {
            int cap = Math.min(careers.size(), 8);
            Date matchTime = new Date();
            double[] cometFive = AhpCareerHelper.convertCometToAhpScores(radarScores);
            double[] resumeFive = null;
            try {
                UserPortrait portraitRow = userMapper.getPortraitByUserId(userId);
                resumeFive = AhpCareerHelper.tryExtractResumeAhpFiveFromUserPortrait(portraitRow);
            } catch (Exception ignore) { /* 无简历画像则仅用 COMET */ }
            double[] mergedAhpFive = AhpCareerHelper.mergeAhpVectors(cometFive, resumeFive, AhpCareerHelper.RESUME_MERGE_WEIGHT_WITH_COMET);
            for (int i = 0; i < cap; i++) {
                Map<String, String> career = careers.get(i);
                if (career == null) continue;
                String jobName = career.get("职业");
                if (jobName == null || jobName.trim().isEmpty()) continue;

                String careerType = AhpCareerHelper.inferCareerType(jobName);
                BigDecimal ahpScore = AhpCareerHelper.calcAhpScore(careerType, mergedAhpFive);
                BigDecimal aiScore = new BigDecimal("75");
                String md = career.get("匹配度");
                if (md != null) {
                    try {
                        aiScore = new BigDecimal(md.replace("%", "").trim());
                    } catch (Exception ignored) { /* keep default */ }
                }
                // AHP 来自用户雷达；LLM「匹配度」常系统性偏保守。二者不应严重背离，否则出现「测评很好但分数很低」。
                double ahpD = ahpScore.doubleValue();
                double aiD = Math.min(98, Math.max(aiScore.doubleValue(), 0));
                double alignedAi = Math.max(aiD, Math.min(ahpD * 0.88 + 6, 96));
                double blended = ahpD * 0.62 + alignedAi * 0.38;
                BigDecimal finalScore = java.math.BigDecimal.valueOf(Math.min(99, blended))
                        .setScale(2, java.math.RoundingMode.HALF_UP);

                CareerMatchResult row = new CareerMatchResult();
                row.setUserId(userId);
                row.setTop1Job(jobName.trim());
                row.setMatchScore(finalScore);
                row.setTop2Job(null);
                row.setTop2Score(null);
                row.setMatchTime(matchTime);
                row.setIsFavorite(0);

                careerMatchResultMapper.addCareerMatchResult(row);
                Integer mid = row.getMatchId();
                if (mid != null) {
                    try {
                        insertSkillGapRowFromReport(mid, reportData, i);
                    } catch (Exception ex) {
                        log.warn("写入技能差距失败 matchId={}", mid, ex);
                    }
                }
                log.info("[AHP链路] user={} assessment={} matchId={} job={} finalScore={}",
                        userId, assessmentId, mid, jobName, finalScore);
            }
        } catch (Exception e) {
            log.error("创建职业匹配记录失败", e);
            throw e;
        }
    }

    @SuppressWarnings("unchecked")
    private String buildSkillGapSummaryFromReport(Map<String, Object> reportData) {
        if (reportData == null) return "";
        Object arr = reportData.get("skill_gap_analysis");
        if (!(arr instanceof List)) return "";
        StringBuilder sb = new StringBuilder();
        for (Object o : (List<?>) arr) {
            if (!(o instanceof Map)) continue;
            Map<String, Object> m = (Map<String, Object>) o;
            Object dim = m.get("dimension");
            Object cur = m.get("current_score");
            Object tgt = m.get("target_score");
            if (dim != null) {
                sb.append(dim);
                if (cur != null || tgt != null) {
                    sb.append("（当前").append(cur != null ? cur : "—")
                            .append("→目标").append(tgt != null ? tgt : "—").append("）");
                }
                sb.append("：");
            }
            Object res = m.get("resources");
            if (res instanceof List) {
                for (Object r : (List<?>) res) {
                    if (r != null) sb.append(r).append("；");
                }
            }
            sb.append("\n");
        }
        return sb.toString().trim();
    }

    @SuppressWarnings("unchecked")
    private String firstResourceFromGapAnalysis(Map<String, Object> reportData) {
        if (reportData == null) return "见硬技能差距中的学习资源列表";
        Object arr = reportData.get("skill_gap_analysis");
        if (!(arr instanceof List)) return "结合测评报告「技能差距」条目选课与实践";
        for (Object o : (List<?>) arr) {
            if (!(o instanceof Map)) continue;
            Object res = ((Map<String, Object>) o).get("resources");
            if (res instanceof List && !((List<?>) res).isEmpty()) {
                Object first = ((List<?>) res).get(0);
                if (first != null) return String.valueOf(first);
            }
        }
        return "结合测评报告「技能差距」条目选课与实践";
    }

    private void insertSkillGapRowFromReport(int matchId, Map<String, Object> reportData, int index) {
        String summary = buildSkillGapSummaryFromReport(reportData);
        if (summary.length() > 2000) {
            summary = summary.substring(0, 2000) + "…";
        }
        SkillGap g = new SkillGap();
        g.setMatch_id(matchId);
        g.setGap_level(Math.min(3, 1 + index / 3));
        g.setHard_skill_gap(summary.isEmpty()
                ? "基于本次深度测评 COMET 维度短板，请优先补齐目标岗位核心技能（编程/工具/业务理解等）。"
                : summary);
        g.setRequired_course(firstResourceFromGapAnalysis(reportData));
        g.setSoft_skill_gap("团队协作、沟通表达、结构化输出、时间管理");
        g.setRequired_certificate("按目标岗位 JD 准备语言/职业资格等认证");
        g.setGap_report_url(null);
        userMapper.insertSkillGapAnalysis(g);
    }

    /**
     * 将深度测评结果写回 Neo4j（通过 Node 服务），沉淀为深度画像
     */
    private void persistDeepPortraitToNeo4j(Integer userId,
                                            Map<String, Object> reportData,
                                            Object radarScores,
                                            List<Map<String, String>> careers) {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(nodeBaseUrl + "/api/portrait/deep-update");
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            connection.setDoOutput(true);
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(15000);

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("userId", userId);
            payload.put("reportData", reportData);
            payload.put("radarScores", radarScores);
            payload.put("careers", careers == null ? Collections.emptyList() : careers);
            payload.put("updatedAt", System.currentTimeMillis());

            byte[] body = objectMapper.writeValueAsBytes(payload);
            try (OutputStream os = connection.getOutputStream()) {
                os.write(body);
            }

            int code = connection.getResponseCode();
            if (code < 200 || code >= 300) {
                String msg = "";
                try (InputStream es = connection.getErrorStream()) {
                    if (es != null) {
                        byte[] buf = new byte[1024];
                        int len;
                        StringBuilder sb = new StringBuilder();
                        while ((len = es.read(buf)) != -1) {
                            sb.append(new String(buf, 0, len, StandardCharsets.UTF_8));
                        }
                        msg = sb.toString();
                    }
                }
                log.warn("深度画像写回Neo4j失败，HTTP {}: {}", code, msg);
            } else {
                log.info("深度画像写回Neo4j成功，userId={}", userId);
            }
        } catch (Exception e) {
            log.warn("调用Node深度画像写回接口异常", e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    @Override
    public Result getStepGuidedQuestion(Long assessmentId, Integer currentQuestion, Integer currentStep,
                                       String lastAnswer, String answerQuality) {
        try {
            log.info("获取结构化问题，测评ID: {}, 题序: {}, 步序: {}", assessmentId, currentQuestion, currentStep);
            
            // 调用分步引导服务获取问题配置
            AiStepGuidedServiceImpl stepService = new AiStepGuidedServiceImpl();
            return stepService.getStepGuidedQuestion(assessmentId, currentQuestion, currentStep, lastAnswer, answerQuality);
        } catch (Exception e) {
            log.error("获取结构化问题失败", e);
            return Result.error("获取问题失败: " + e.getMessage());
        }
    }

    @Override
    public Result submitStepAnswer(Long assessmentId, Integer currentQuestion, Integer currentStep,
                                   String selectedOptions, String supplement, String answerQuality) {
        try {
            log.info("提交步骤答案，测评ID: {}, 题序: {}, 步序: {}", assessmentId, currentQuestion, currentStep);
            
            AiStepGuidedServiceImpl stepService = new AiStepGuidedServiceImpl();
            return stepService.submitStepAnswer(assessmentId, currentQuestion, currentStep, selectedOptions, supplement, answerQuality);
        } catch (Exception e) {
            log.error("提交步骤答案失败", e);
            return Result.error("提交失败: " + e.getMessage());
        }
    }

    @Override
    public Result getStepProgress(Long assessmentId) {
        try {
            log.info("获取分步测评进度，测评ID: {}", assessmentId);
            
            AiStepGuidedServiceImpl stepService = new AiStepGuidedServiceImpl();
            return stepService.getStepProgress(assessmentId);
        } catch (Exception e) {
            log.error("获取进度失败", e);
            return Result.error("获取进度失败: " + e.getMessage());
        }
    }

    @Override
    public Result getQuickExamples(Integer currentQuestion, Integer currentStep) {
        try {
            log.info("获取快捷示例，题序: {}, 步序: {}", currentQuestion, currentStep);
            
            AiStepGuidedServiceImpl stepService = new AiStepGuidedServiceImpl();
            return stepService.getQuickExamples(currentQuestion, currentStep);
        } catch (Exception e) {
            log.error("获取快捷示例失败", e);
            return Result.error("获取示例失败: " + e.getMessage());
        }
    }
}
