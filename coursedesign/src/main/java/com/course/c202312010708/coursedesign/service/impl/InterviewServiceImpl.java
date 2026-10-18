package com.course.c202312010708.coursedesign.service.impl;

import com.course.c202312010708.coursedesign.mapper.InterviewQuestionMapper;
import com.course.c202312010708.coursedesign.mapper.InterviewQuestionBankMapper;
import com.course.c202312010708.coursedesign.mapper.InterviewReportMapper;
import com.course.c202312010708.coursedesign.mapper.SimulationInterviewMapper;
import com.course.c202312010708.coursedesign.mapper.UserMapper;
import com.course.c202312010708.coursedesign.model.InterviewQuestion;
import com.course.c202312010708.coursedesign.model.InterviewQuestionBank;
import com.course.c202312010708.coursedesign.model.InterviewReport;
import com.course.c202312010708.coursedesign.model.SimulationInterview;
import com.course.c202312010708.coursedesign.model.User;
import com.course.c202312010708.coursedesign.model.UserPortrait;
import com.course.c202312010708.coursedesign.service.InterviewService;
import com.course.c202312010708.coursedesign.service.UserCareerTimelineService;
import com.course.c202312010708.coursedesign.service.UserService;
import com.course.c202312010708.coursedesign.vo.InterviewVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Slf4j
public class InterviewServiceImpl implements InterviewService {

    @Autowired
    private SimulationInterviewMapper interviewMapper;

    @Autowired
    private InterviewQuestionMapper questionMapper;

    @Autowired
    private InterviewQuestionBankMapper questionBankMapper;

    @Autowired
    private InterviewReportMapper reportMapper;

    @Autowired
    private UserService userService;

    @Autowired
    private UserMapper userMapper;

    @Autowired(required = false)
    private UserCareerTimelineService userCareerTimelineService;

    @Value("${ai.node.base-url:http://127.0.0.1:3000}")
    private String nodeBaseUrl;

    @Value("${ai.openai.api-key}")
    private String aiApiKey;

    @Value("${ai.openai.base-url}")
    private String aiBaseUrl;

    @Value("${ai.openai.model:deepseek-v4-pro}")
    private String aiModel;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Transactional
    @Override
    public SimulationInterview createInterviewWithQuestions(Integer userId, String interviewType) {
        // 校验用户是否存在
        User user = userService.getUserById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在，无法创建面试");
        }

        // 保存面试记录
        SimulationInterview interview = new SimulationInterview();
        interview.setUserId(userId);
        interview.setInterviewType(interviewType != null ? interviewType : "技术");
        interview.setInterviewDate(LocalDateTime.now());
        interview.setInterviewer("AI面试官");
        interview.setStatus("未开始");
        interview.setCreateTime(LocalDateTime.now());

        interviewMapper.insert(interview);

        // 生成面试问题
        List<InterviewQuestion> questions = generateQuestionsByAI(userId, interviewType, interview.getId());
        if (questions != null && !questions.isEmpty()) {
            questionMapper.batchInsert(questions);
        }

        return interview;
    }

    @Transactional
    @Override
    public boolean submitQuestionAnswer(Integer interviewId, Integer questionId, String answer, Integer score) {
        // 首先尝试通过 questionId 查找
        InterviewQuestion question = questionMapper.selectById(questionId);

        // 如果找不到，尝试通过 interviewId 查找所有问题，然后匹配
        if (question == null) {
            List<InterviewQuestion> questions = questionMapper.selectByInterviewId(interviewId);
            if (questions != null && !questions.isEmpty()) {
                // 尝试找到匹配的问题（通过 sortOrder 或者第一个未回答的）
                for (InterviewQuestion q : questions) {
                    if (q.getId().equals(questionId)) {
                        question = q;
                        break;
                    }
                }
            }
        }

        // 如果还是找不到，使用第一个问题
        if (question == null) {
            List<InterviewQuestion> allQuestions = questionMapper.selectByInterviewId(interviewId);
            if (allQuestions != null && !allQuestions.isEmpty()) {
                // 找到第一个未回答的问题
                question = allQuestions.stream()
                    .filter(q -> q.getAnswer() == null || q.getAnswer().trim().isEmpty())
                    .findFirst()
                    .orElse(allQuestions.get(0));
            }
        }

        if (question == null) {
            throw new RuntimeException("问题不存在，请重新创建面试");
        }
        if (question.getInterviewId() == null || !question.getInterviewId().equals(interviewId)) {
            throw new RuntimeException("问题归属错误");
        }

        // 提交回答
        question.setAnswer(answer);
        question.setScore(score != null ? score : 0);
        aiScoreAndAnalyze(question, answer);

        // 更新问题
        int updateCount = questionMapper.updateById(question);

        // 更新面试状态为"进行中"
        SimulationInterview interview = interviewMapper.selectById(interviewId);
        if (interview != null && "未开始".equals(interview.getStatus())) {
            interview.setStatus("进行中");
            interviewMapper.updateById(interview);
        }

        return updateCount > 0;
    }

    @Transactional
    @Override
    public InterviewReport generateInterviewReport(Integer interviewId) {
        // 校验面试存在性
        SimulationInterview interview = interviewMapper.selectById(interviewId);
        if (interview == null) {
            throw new RuntimeException("面试不存在");
        }

        // 查询所有问题
        List<InterviewQuestion> questions = questionMapper.selectByInterviewId(interviewId);
        if (questions.isEmpty()) {
            throw new RuntimeException("无问题记录，无法生成报告");
        }

        // 计算总分
        int totalScore = questions.stream().mapToInt(InterviewQuestion::getScore).sum();

        // 生成报告
        InterviewReport report = new InterviewReport();
        report.setInterviewId(interviewId);
        report.setTotalScore(totalScore);
        report.setConclusion(totalScore >= 70 ? "面试表现良好，基础扎实" : "面试表现有待提升，需加强核心能力");
        report.setSuggestion("结合用户画像的技能缺口，针对性练习薄弱环节，多参与模拟面试提升表达能力");
        report.setAiDetailedAnalysis(generateDetailedReportByAI(interviewId, questions));
        report.setReportTime(LocalDateTime.now());

        // 保存报告
        reportMapper.insert(report);

        // 更新面试状态为"已完成"
        interview.setStatus("已完成");
        interviewMapper.updateById(interview);

        syncInterviewFeedbackToPortraitAndGraph(interview.getUserId(), interview, report, questions.size());

        return report;
    }

    /**
     * 面试/复评结果回写：MySQL user_portrait 追加摘要 + Neo4j 用户子图 InterviewRound 节点
     */
    private void syncInterviewFeedbackToPortraitAndGraph(Integer userId, SimulationInterview interview, InterviewReport report, int questionCount) {
        if (userId == null || report == null) {
            return;
        }
        try {
            UserPortrait existing = userMapper.getPortraitByUserId(userId);
            if (existing != null) {
                UserPortrait p = new UserPortrait();
                p.setUser_id(userId);
                int oldAbility = existing.getAbility_score();
                // 面试总分归一化到 0-100（每题满分 100，取平均）
                int normScore = questionCount > 0
                        ? (int) Math.round(report.getTotalScore() / (double) questionCount)
                        : report.getTotalScore();
                normScore = Math.max(0, Math.min(100, normScore));
                int newAbility = oldAbility == 0 ? normScore : (int) Math.round((oldAbility + normScore) / 2.0);
                p.setAbility_score(newAbility);
                p.setPersonality_trait(existing.getPersonality_trait());
                String note = String.format(
                        "\n【模拟面试反馈 %s】岗位方向:%s 总分:%d %s",
                        report.getReportTime(),
                        interview.getInterviewType() != null ? interview.getInterviewType() : "",
                        report.getTotalScore(),
                        report.getConclusion() != null ? report.getConclusion() : ""
                );
                String dev = existing.getDevelopment_suggestion() != null ? existing.getDevelopment_suggestion() : "";
                p.setDevelopment_suggestion((dev + note).length() > 3900 ? (dev + note).substring(0, 3900) : dev + note);
                String analysis = existing.getComprehensive_analysis() != null ? existing.getComprehensive_analysis() : "";
                String aiBit = report.getAiDetailedAnalysis() != null ? report.getAiDetailedAnalysis() : "";
                if (aiBit.length() > 1200) {
                    aiBit = aiBit.substring(0, 1200) + "…";
                }
                p.setComprehensive_analysis(
                        (analysis + "\n【面试AI分析摘要】" + aiBit).length() > 3900
                                ? (analysis + "\n【面试AI分析摘要】" + aiBit).substring(0, 3900)
                                : analysis + "\n【面试AI分析摘要】" + aiBit
                );
                userMapper.updateUserPortrait(p);
            }
        } catch (Exception e) {
            log.warn("面试结果写回用户画像失败 userId={}", userId, e);
        }
        postInterviewFeedbackToNode(userId, interview, report);
        try {
            if (userCareerTimelineService != null) {
                Map<String, Object> sum = new LinkedHashMap<>();
                sum.put("totalScore", report.getTotalScore());
                sum.put("conclusion", report.getConclusion());
                sum.put("suggestion", report.getSuggestion());
                sum.put("interviewType", interview.getInterviewType());
                userCareerTimelineService.onMockInterviewReport(userId, interview.getId(), sum);
            }
        } catch (Exception e) {
            log.warn("职业快照：模拟面试事件写入失败 userId={}", userId, e);
        }
    }

    private void postInterviewFeedbackToNode(Integer userId, SimulationInterview interview, InterviewReport report) {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(nodeBaseUrl + "/api/portrait/interview-feedback");
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            connection.setDoOutput(true);
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(12000);
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("userId", userId);
            payload.put("interviewId", interview.getId());
            payload.put("totalScore", report.getTotalScore());
            payload.put("conclusion", report.getConclusion());
            payload.put("suggestion", report.getSuggestion());
            payload.put("aiAnalysis", report.getAiDetailedAnalysis());
            payload.put("interviewType", interview.getInterviewType());
            payload.put("source", "spring_simulation");
            byte[] body = objectMapper.writeValueAsBytes(payload);
            try (OutputStream os = connection.getOutputStream()) {
                os.write(body);
            }
            int code = connection.getResponseCode();
            if (code < 200 || code >= 300) {
                log.warn("Neo4j 面试回写 HTTP {} userId={}", code, userId);
            }
        } catch (Exception e) {
            log.warn("调用 Node 面试回写接口失败 userId={}", userId, e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    @Override
    public List<InterviewVO> getInterviewsByUserId(Integer userId) {
        List<SimulationInterview> interviews = interviewMapper.selectByUserId(userId);
        return interviews.stream().map(this::buildInterviewVO).collect(Collectors.toList());
    }

    @Override
    public InterviewVO getInterviewById(Integer interviewId) {
        SimulationInterview interview = interviewMapper.selectById(interviewId);
        if (interview == null) {
            throw new RuntimeException("面试不存在");
        }
        return buildInterviewVO(interview);
    }

    // 在 InterviewServiceImpl 中修改 listByPage 方法
    @Override
    public PageInfo<SimulationInterview> getInterviewsByPage(int pageNum, int pageSize, String interviewer, String status) {
        PageHelper.startPage(pageNum, pageSize);

        // 构建查询条件
        Map<String, Object> params = new HashMap<>();
        if (interviewer != null && !interviewer.trim().isEmpty()) {
            params.put("interviewer", interviewer.trim());
        }
        if (status != null && !status.trim().isEmpty()) {
            params.put("status", status.trim());
        }

        List<SimulationInterview> interviews;
        if (params.isEmpty()) {
            // 如果没有筛选条件，查询所有
            interviews = interviewMapper.selectAll();
        } else {
            // 如果有筛选条件，调用带条件的查询方法
            interviews = interviewMapper.selectByCondition(params);
        }

        // 为null的字段设置默认值（不设置userId，让数据库的真实值透传到前端）
        interviews.forEach(interview -> {
            if (interview.getInterviewType() == null) interview.setInterviewType("未设置");
            if (interview.getInterviewDate() == null) interview.setInterviewDate(LocalDateTime.now());
            if (interview.getCreateTime() == null) interview.setCreateTime(LocalDateTime.now());
            if (interview.getInterviewer() == null) interview.setInterviewer("AI面试官");
            if (interview.getStatus() == null) interview.setStatus("未开始");
        });

        return new PageInfo<>(interviews);
    }

    @Transactional
    @Override
    public boolean updateInterview(SimulationInterview interview) {
        SimulationInterview existingInterview = interviewMapper.selectById(interview.getId());
        if (existingInterview == null) {
            throw new RuntimeException("面试不存在");
        }

        int updateCount = interviewMapper.updateById(interview);
        return updateCount > 0;
    }

    @Transactional
    @Override
    public boolean deleteInterview(Integer interviewId) {
        // 先删除报告
        reportMapper.deleteByInterviewId(interviewId);

        // 再删除问题
        questionMapper.deleteByInterviewId(interviewId);

        // 最后删除面试
        int deleteCount = interviewMapper.deleteById(interviewId);

        return deleteCount > 0;
    }

    @Transactional
    @Override
    public boolean batchDeleteInterviews(List<Integer> interviewIds) {
        if (interviewIds == null || interviewIds.isEmpty()) {
            throw new RuntimeException("请选择要删除的面试");
        }

        for (Integer interviewId : interviewIds) {
            deleteInterview(interviewId);
        }

        return true;
    }

    @Override
    public Map<String, Integer> getInterviewStats() {
        Map<String, Integer> stats = new HashMap<>();
        List<SimulationInterview> allInterviews = interviewMapper.selectAll();

        long notStarted = allInterviews.stream().filter(i -> "未开始".equals(i.getStatus())).count();
        long inProgress = allInterviews.stream().filter(i -> "进行中".equals(i.getStatus())).count();
        long completed = allInterviews.stream().filter(i -> "已完成".equals(i.getStatus())).count();

        stats.put("未开始", (int) notStarted);
        stats.put("进行中", (int) inProgress);
        stats.put("已完成", (int) completed);

        return stats;
    }

    // ------------------- 私有辅助方法 -------------------
    private InterviewVO buildInterviewVO(SimulationInterview interview) {
        InterviewVO vo = new InterviewVO();
        vo.setInterview(interview);
        vo.setQuestions(questionMapper.selectByInterviewId(interview.getId()));
        vo.setReport(reportMapper.selectByInterviewId(interview.getId()));
        return vo;
    }

    private List<InterviewQuestion> generateQuestionsByAI(Integer userId, String interviewType, Integer interviewId) {
        List<InterviewQuestion> questions = new ArrayList<>();

        if ("技术".equals(interviewType)) {
            // 从题库抽 5 道技术题 + 1 道综合
            List<InterviewQuestionBank> bank = questionBankMapper.selectRandomTechnical(5);
            int order = 1;
            if (bank != null) {
                for (InterviewQuestionBank b : bank) {
                    questions.add(buildQuestion(interviewId, "【" + b.getCategory() + "】" + b.getQuestion(), order++, b.getAnswer()));
                }
            }
            questions.add(buildQuestion(interviewId, "请简述你最熟悉的技术栈及项目应用场景", order));
        } else if ("HR".equals(interviewType)) {
            questions.add(buildQuestion(interviewId, "请描述一次你团队协作的经历，你在其中扮演的角色", 1));
            questions.add(buildQuestion(interviewId, "你为什么选择这个职业方向？", 2));
            questions.add(buildQuestion(interviewId, "你未来3年的职业规划是什么？", 3));
        } else {
            // 综合：3 道技术题 + 2 道行为题
            List<InterviewQuestionBank> bank = questionBankMapper.selectRandomTechnical(3);
            int order = 1;
            if (bank != null) {
                for (InterviewQuestionBank b : bank) {
                    questions.add(buildQuestion(interviewId, "【" + b.getCategory() + "】" + b.getQuestion(), order++, b.getAnswer()));
                }
            }
            questions.add(buildQuestion(interviewId, "请介绍你的核心竞争力", order++));
            questions.add(buildQuestion(interviewId, "你如何看待工作与生活的平衡？", order));
        }
        return questions;
    }

    private InterviewQuestion buildQuestion(Integer interviewId, String questionText, int sortOrder) {
        InterviewQuestion question = new InterviewQuestion();
        question.setInterviewId(interviewId);
        question.setQuestion(questionText);
        question.setSortOrder(sortOrder);
        question.setScore(0);
        question.setAnswer("");
        question.setAiAnalysis("");
        question.setAiSuggestion("");
        return question;
    }

    private InterviewQuestion buildQuestion(Integer interviewId, String questionText, int sortOrder, String correctAnswer) {
        InterviewQuestion question = buildQuestion(interviewId, questionText, sortOrder);
        question.setCorrectAnswer(correctAnswer);
        return question;
    }

    private void aiScoreAndAnalyze(InterviewQuestion question, String userAnswer) {
        if (userAnswer == null || userAnswer.trim().isEmpty()) {
            question.setScore(0);
            question.setAiAnalysis("未作答");
            return;
        }
        try {
            List<Map<String, String>> messages = new ArrayList<>();
            Map<String, String> sys = new HashMap<>();
            sys.put("role", "system");
            sys.put("content", "你是严格的面试官。根据参考答案给候选人回答打分（0-100 整数）并给出 40 字以内简短评价。只输出 JSON：{\"score\":80,\"comment\":\"评价\"}");
            messages.add(sys);
            Map<String, String> usr = new HashMap<>();
            usr.put("role", "user");
            usr.put("content", "面试题：" + question.getQuestion()
                    + "\n参考答案：" + (question.getCorrectAnswer() != null ? question.getCorrectAnswer() : "无")
                    + "\n候选人回答：" + userAnswer);
            messages.add(usr);

            Map<String, Object> reqBody = new LinkedHashMap<>();
            reqBody.put("model", aiModel);
            reqBody.put("messages", messages);
            reqBody.put("temperature", 0.3);
            reqBody.put("max_tokens", 300);

            String resp = callAI(reqBody);
            JsonNode node = objectMapper.readTree(resp);
            String content = node.path("choices").get(0).path("message").path("content").asText();
            JsonNode parsed = objectMapper.readTree(extractJson(content));
            JsonNode scoreNode = parsed.path("score");
            int score = scoreNode.isNumber()
                    ? scoreNode.asInt(60)
                    : parseIntSafe(scoreNode.asText(), 60);
            score = Math.max(0, Math.min(100, score));
            String comment = parsed.path("comment").asText("表现一般");
            question.setScore(score);
            question.setAiAnalysis(comment);
        } catch (Exception e) {
            log.warn("AI打分失败，使用默认分 questionId={}", question.getId(), e);
            question.setScore(60);
            question.setAiAnalysis("AI评分暂不可用，默认 60 分");
        }
    }

    private String extractJson(String content) {
        if (content == null) return "{}";
        int s = content.indexOf('{');
        int e = content.lastIndexOf('}');
        if (s >= 0 && e > s) return content.substring(s, e + 1);
        return "{}";
    }

    private int parseIntSafe(String s, int def) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return def;
        }
    }

    private String callAI(Map<String, Object> reqBody) throws Exception {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(aiBaseUrl + "/chat/completions");
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            connection.setRequestProperty("Authorization", "Bearer " + aiApiKey);
            connection.setDoOutput(true);
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(20000);
            try (OutputStream os = connection.getOutputStream()) {
                os.write(objectMapper.writeValueAsBytes(reqBody));
            }
            int code = connection.getResponseCode();
            java.io.InputStream is = code >= 200 && code < 300 ? connection.getInputStream() : connection.getErrorStream();
            byte[] bytes = is.readAllBytes();
            return new String(bytes, StandardCharsets.UTF_8);
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private String generateDetailedReportByAI(Integer interviewId, List<InterviewQuestion> questions) {
        return "根据用户回答，核心优势：基础知识点掌握清晰；薄弱环节：项目经验细节描述不足、问题解决思路不够完整。建议结合职业画像中的技能缺口，补充相关项目实战，提升逻辑表达能力，重点练习场景化问题的应对思路。";
    }
}