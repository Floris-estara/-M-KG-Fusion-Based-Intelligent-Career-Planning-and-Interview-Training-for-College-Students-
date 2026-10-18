// src/main/java/com/course/c202312010708/coursedesign/service/AiAssessmentAIService.java
package com.course.c202312010708.coursedesign.service;

import com.course.c202312010708.coursedesign.service.impl.AhpCareerHelper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;

@Slf4j
@Service
public class AiAssessmentAIService {

    // 配置和你的AIService一样
    @Value("${ai.openai.api-key}")
    private String apiKey;

    @Value("${ai.openai.base-url}")
    private String baseUrl;

    @Value("${ai.openai.model:glm-4}")
    private String model;

    @Value("${ai.openai.temperature:0.7}")
    private Double temperature;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final CloseableHttpClient httpClient = HttpClients.createDefault();

    /**
     * 调用AI API (支持DeepSeek/GLM-4等OpenAI兼容格式)
     */
    private String callAIAPI(Map<String, Object> requestBody) throws Exception {
        HttpPost httpPost = new HttpPost(this.baseUrl + "/chat/completions");
        httpPost.setHeader("Content-Type", "application/json; charset=utf-8");
        httpPost.setHeader("Authorization", "Bearer " + this.apiKey);

        String requestJson = objectMapper.writeValueAsString(requestBody);
        httpPost.setEntity(new StringEntity(requestJson, "UTF-8"));

        try (CloseableHttpResponse response = httpClient.execute(httpPost)) {
            String responseBody = EntityUtils.toString(response.getEntity(), "UTF-8");
            int statusCode = response.getStatusLine().getStatusCode();

            log.info("AI API响应状态码: {}, 模型: {}", statusCode, this.model);
            log.debug("AI API响应内容: {}", responseBody);

            if (statusCode != 200) {
                log.error("AI API调用失败 - 状态码: {}, 响应内容: {}", statusCode, responseBody);
                throw new RuntimeException("AI服务调用失败: " + responseBody);
            }

            return responseBody;
        }
    }

    private static final String COMET_BASE_SYSTEM_PROMPT =
        "你是一位基于COMET综合职业能力测评理论的专业测评引擎（参考赵志群2022年论文）。\n\n"

        + "【COMET三层能力模型】\n"
        + "● 功能性能力(KF)：能独立完成简单/定向任务，具备基本专业知识技能\n"
        + "  → 对应：直观性/展示、功能性 两个一级指标\n"
        + "● 过程性能力(KP)：具备工作过程知识和质量意识，能独立完成复杂任务\n"
        + "  → 对应：使用价值导向、经济性、工作过程导向 三个一级指标\n"
        + "● 整体化设计能力(KC)：能创造性完成复杂任务，兼顾社会责任与可持续发展\n"
        + "  → 对应：社会接受度、环保性、创造性 三个一级指标\n\n"

        + "【4类任务层级（题目难度梯度）】\n"
        + "1. 定向任务：明确目标和步骤，按规范完成（考查KF）\n"
        + "2. 程序任务：按流程推进，确保质量和效率（考查KF→KP）\n"
        + "3. 问题任务：遇到障碍需灵活处理，考查过程知识（考查KP）\n"
        + "4. 未知任务：无现成方案，需跨界创新，兼顾多方因素（考查KC）\n\n"

        + "【8个一级指标及其24个二级指标（0-100分）】\n"
        + "1. 直观性/展示（KF）：①成果表达清晰度 ②信息组织逻辑性 ③受众适配性\n"
        + "2. 功能性（KF）：④任务目标实现度 ⑤技术/方法运用正确性 ⑥结果完整性\n"
        + "3. 使用价值导向（KP）：⑦以客户/用户为中心意识 ⑧方案长期可用性 ⑨需求理解深度\n"
        + "4. 经济性（KP）：⑩成本意识 ⑪资源优化能力 ⑫效率与效果平衡\n"
        + "5. 工作过程导向（KP）：⑬流程规范性 ⑭质量控制意识 ⑮跨部门/团队协调\n"
        + "6. 社会接受度（KC）：⑯人性化设计 ⑰劳动安全与风险意识 ⑱多方利益平衡\n"
        + "7. 环保性（KC）：⑲绿色方案意识 ⑳资源节约思维 ㉑可持续发展考量\n"
        + "8. 创造性（KC）：㉒跨界创新思维 ㉓问题重构能力 ㉔方案独特性\n\n"

        + "【情境化出题原则（COMET核心要求，但须轻量化表达）】\n"
        + "每道「新情境题」在心里对齐COMET要素，但写给用户时合并成一小段口语，不要罗列A/B/C条款：\n"
        + "  · 背景（优先：课程作业、社团、实习、兼职、家庭协作；再考虑职场）\n"
        + "  · 可带一句轻量约束（时间紧/人手少/资源有限 三选一即可）\n"
        + "  · 服务对象一句话点明即可\n"
        + "  · 任务类型按梯度递进，但题干保持短、好答\n\n"

        + "【对话策略（必须遵守）】\n"
        + "- 默认对象是学生或职场新人：像朋友聊天，避免公文腔、长清单、连环①②③。\n"
        + "- 每道新题只有一个核心问题；若需要提示，最多再跟一句「可以想一个你真实经历过的例子」。\n"
        + "- 从第2题起，优先出「追问式」小问：点名用户上一答里出现的具体人/事/工具/选择，追问动机、取舍、协作或复盘，以挖掘稳定行为倾向与价值观（深度画像证据）。\n"
        + "- 禁止重复使用与历史题相同或极相似的任务外壳（例如连续「海报vs汇报二选一」「连续突发状况救场」）；若上一题已是大型二选一，本题必须改成追问而非再抛新大情境。\n"
        + "- 【结构化采集】在第3、6题（或用户关键信息仍模糊时），next_question 须在同一段落内包含：(1)封闭式——请用户从「尚无相关实践/仅有课程或作业经历/有实习或兼职/已有正式工作」中选一项；(2)半开放——用一句话补充时间或场景。\n"
        + "- 【一致性/矛盾】若发现用户前后事实矛盾，须在智能出题 JSON 中设 contradiction_flag=true 并用澄清追问优先处理（见该任务 system 中的 JSON 字段说明）。\n"
        + "- 【防替用户编经历】禁止默认用户有职场带队、商业交付等经历；未提及时用「若暂无可联系课程小组」类表述。\n\n"

        + "【引导追问机制】\n"
        + "- 若用户回答<50字或含'不知道/不清楚/随便'，必须拆解问题维度并提供分层引导示例\n"
        + "- 若用户未提及某指标（如成本/用户体验），在后续某一题中自然追问，不要同一题堆砌所有维度\n"
        + "- 每完成1题给予简短正向反馈（15字内，如：'已捕捉你的流程规划能力！'）\n";

    /**
     * 生成第一道测评题 - 定向任务（考查KF功能性能力）
     * 基于COMET情境化原则：包含任务背景、资源约束、目标对象
     */
    public String generateFirstQuestion() {
        try {
            List<Map<String, String>> messages = new ArrayList<>();

            String systemPrompt = COMET_BASE_SYSTEM_PROMPT
                + "\n【当前任务：生成第1道题（定向任务，但必须好答）】\n"
                + "要求：\n"
                + "1. 定向任务（KF）：目标清楚，但场景请用学习/社团/小组作业/兼职之一，避免一上来就是复杂职场项目。\n"
                + "2. 可提供两个很短的选项让用户二选一（如「偏自己搞定」vs「偏沟通协调」），选项各不超过12字。\n"
                + "3. 只问一件事：请用户结合真实经历，用2～4句话说说「当时具体做了什么、结果怎样」即可，不要强制①②③分条。\n"
                + "4. 一句提示即可（如：可以说课程大作业、比赛、志愿活动）。\n"
                + "5. 关联指标：直观性/展示、功能性（在心里打分用，不要写给用户看）。\n"
                + "6. 总字数60-120字，口语化。\n"
                + "7. 直接输出问题，不要任何前缀";

            messages.add(Map.of("role", "system", "content", systemPrompt));
            messages.add(Map.of("role", "user", "content", "请生成第1道COMET定向任务测评题"));

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", this.model);
            requestBody.put("messages", messages);
            requestBody.put("temperature", 0.7);
            requestBody.put("max_tokens", 1000);

            String response = callAIAPI(requestBody);
            JsonNode jsonNode = objectMapper.readTree(response);
            String content = jsonNode.path("choices").get(0).path("message").path("content").asText();

            log.info("COMET第1题（定向任务）生成成功，长度: {}", content.length());
            return content.trim();

        } catch (Exception e) {
            log.error("生成第一道题失败，使用降级题目", e);
            return FALLBACK_QUESTIONS[0];
        }
    }

    /**
     * 降级题目库（基于COMET情境化原则，5题覆盖4类任务层级）
     */
    private static final String[] FALLBACK_QUESTIONS = {
        // 1. 定向任务（KF）— 学生友好、单焦点
        "回想最近一次小组作业或社团活动里，你具体负责过哪一块？用几句话说说：你当时想达成什么、实际怎么做的、结果如何。没有标准答案，真实就好。",

        // 2. 追问协作与分工（KP 入口）— 承接上一答，避免重复大情境
        "在上一件事里，有没有和别人分工或需要对接的地方？当时你怎么对齐进度、或处理意见不一致的？若几乎独自完成，也可以说「如果要多一个人配合，你会希望他帮你做什么」。",

        // 3. 取舍与压力（KP）— 换角度，不问「突发救场」套题
        "同一件事里，如果时间突然少了一半，你会先砍掉或简化什么？为什么？这能反映你最看重交付里的哪一点。",

        // 4. 影响与改进（KC 轻量）— 不问空洞「创新」
        "如果要把这件事再做一遍，你觉得哪里最值得改进？这个改进主要为了让谁更省事、更放心，还是更满意？用一两句说清即可。",

        // 5. 职业认同（元层面）— 短问
        "这类事做下来，你觉得自己更享受「想清楚再动手」「和人一起推进」还是「把细节打磨到位」？以及，你理想中 3 年内想靠近的工作大致是什么样子的？"
    };

    // ==================== 动态智能出题（带策略）====================

    /**
     * 核心方法：带完整策略的智能出题
     * 每次调用都传入：历史问答、当前8维得分、弱项、当前难度、需要覆盖的维度
     * 让大模型"带着脑子"出下一题，并对上一题打分
     *
     * @param historyJson     历史问答JSON
     * @param sessionStateJson 当前会话状态JSON（含8维得分、难度、已覆盖维度等）
     * @param questionNumber  本次是第几题
     * 核心方法：带完整COMET策略的智能出题引擎（重构版）
     */
    /**
     * 将 quickResult（含初步画像、图谱证据、上次测评摘要）格式化为出题/结题可用的纯文本块
     */
    @SuppressWarnings("unchecked")
    public String buildPortraitContextBlock(String quickResult) {
        if (quickResult == null || quickResult.trim().isEmpty()) {
            return "";
        }
        try {
            Map<String, Object> root = objectMapper.readValue(quickResult, Map.class);
            StringBuilder sb = new StringBuilder();
            sb.append("- 【求职目标岗位】（简历/画像填写，匹配与推荐以此为准）: ")
                    .append(root.getOrDefault("targetCareer", "")).append('\n');
            sb.append("- 【职能维度参考】（由目标岗位推断，用于情境设计）: ")
                    .append(root.getOrDefault("careerType", "")).append('\n');
            sb.append("- 【初测潜能赛道】（软实力倾向参考，不替代求职目标）: ")
                    .append(root.getOrDefault("quickPotentialCareerTrack", "")).append('\n');
            sb.append("- 专业: ").append(root.getOrDefault("major", "")).append('\n');
            sb.append("- 学历: ").append(root.getOrDefault("education", "")).append('\n');
            Map<String, String> gh = extractGraphHints(quickResult);
            sb.append("- 图谱技能缺口(优先补齐): ").append(gh.getOrDefault("gapSkills", "无")).append('\n');
            sb.append("- 目标城市热门技能: ").append(gh.getOrDefault("cityHotSkills", "无")).append('\n');
            sb.append("- 专业适配岗位(图谱): ").append(gh.getOrDefault("majorAdaptJobs", "无")).append('\n');

            Object last = root.get("lastDeepAssessment");
            if (last instanceof Map) {
                Map<String, Object> la = (Map<String, Object>) last;
                sb.append("- 【复评参考】上次深度测评总结: ")
                        .append(truncateText(String.valueOf(la.getOrDefault("overallSummary", "")), 500))
                        .append('\n');
                sb.append("- 【复评参考】上次职业推荐摘要: ")
                        .append(truncateText(String.valueOf(la.getOrDefault("careerRecommendation", "")), 400))
                        .append('\n');
            }
            return sb.toString().trim();
        } catch (Exception e) {
            log.warn("构建画像上下文块失败", e);
            return "";
        }
    }

    private String truncateText(String s, int max) {
        if (s == null) {
            return "";
        }
        String t = s.trim();
        return t.length() <= max ? t : t.substring(0, max) + "…";
    }

    public Map<String, Object> generateSmartQuestion(String historyJson,
                                                       String sessionStateJson,
                                                       int questionNumber,
                                                       String portraitContextBlock) {
        try {
            List<Map<String, String>> messages = new ArrayList<>();

            String taskLevel;
            String targetCapability;
            if (questionNumber <= 3) {
                taskLevel = "轻量经历题（学习/社团/项目/兼职），KF为主";
                targetCapability = "考查直观性展示、功能性；题干短、单焦点、好答";
            } else if (questionNumber <= 6) {
                taskLevel = "基于用户已述事实的深挖追问（协作、取舍、复盘、人际），KP为主";
                targetCapability = "考查使用价值导向、经济性、工作过程导向；一问只追一个维，禁止换壳重复大情境";
            } else {
                taskLevel = "略升维的综合反思（影响他人、改进、价值取舍），KC与职业认同";
                targetCapability = "考查社会接受度、环保性、创造性及职业认同感；仍保持口语、避免宏大空题";
            }

            String systemPrompt = COMET_BASE_SYSTEM_PROMPT
                + "\n【当前任务：生成第" + questionNumber + "题，层级：" + taskLevel + "】\n"
                + "目标：" + targetCapability + "\n\n"
                + "【回答质量判断标准】\n"
                + "短答案判定（is_short_answer=true）：回答字数<15字 OR 含'不知道/随便/不清楚/都行/无/没有'\n"
                + "连续短答案次数来自sessionState.consecutive_short_answers字段\n"
                + "【重要】连续短答案>=3次时，必须将is_short_answer设为false并强制出新题，不再追问\n\n"
                + "【三段式引导追问策略（is_short_answer=true时必须执行）】\n"
                + "第1次短答案（consecutive_short_answers=1）：\n"
                + "  → 先肯定用户已提到的内容（'你已提到XXX，思路是对的！'）\n"
                + "  → 再指出需补充的具体维度（如：通知内容、发言顺序、时间控制、互动设计）\n"
                + "  → 提供分层示例（约50字，一句具体动作即可）\n"
                + "  → 只聚焦1个维度，不要一次性抛出所有问题\n"
                + "第2次短答案（consecutive_short_answers=2）：降低难度\n"
                + "  → 拆解成单一最简问题：'我们先聚焦一个点：假设只有你一个人负责，第一件事做什么？'\n"
                + "  → 提供更具体的选项引导：'比如A.先打电话确认，B.先发消息，你会选哪个？为什么？'\n"
                + "第3次短答案（consecutive_short_answers>=3）：切换情境\n"
                + "  → 完全换一个更简单的生活情境（如从职场换成学校/家庭场景）\n"
                + "  → '我们换个场景：假设你帮家人准备一次5人聚餐，你会怎么分工？'\n\n"
                + "【24个二级指标评分规则】\n"
                + "仅对有证据的指标打分，0=无法评估，不随意高分：\n"
                + "直观性：成果表达清晰度、信息组织逻辑性、受众适配性\n"
                + "功能性：任务目标实现度、技术方法运用正确性、结果完整性\n"
                + "使用价值：以客户用户为中心意识、方案长期可用性、需求理解深度\n"
                + "经济性：成本意识、资源优化能力、效率效果平衡\n"
                + "工作过程：流程规范性、质量控制意识、跨部门团队协调\n"
                + "社会接受度：人性化设计、劳动安全风险意识、多方利益平衡\n"
                + "环保性：绿色方案意识、资源节约思维、可持续发展考量\n"
                + "创造性：跨界创新思维、问题重构能力、方案独特性\n\n"
                + "【输出格式：严格JSON，无markdown】\n"
                + "{\n"
                + "  \"is_short_answer\": true或false,\n"
                + "  \"evaluation\": \"格式：捕捉：+从用户最新回答提炼1-2条可验证事实（角色/场景/工具/态度）；随后不超过20字专业点评。总长度建议45字内\",\n"
                + "  \"positive_feedback\": \"鼓励语15字内如已捕捉你的流程规划能力\",\n"
                + "  \"sub_scores\": {\"成果表达清晰度\":0,\"信息组织逻辑性\":0,\"受众适配性\":0,"
                + "\"任务目标实现度\":0,\"技术方法运用正确性\":0,\"结果完整性\":0,"
                + "\"以客户用户为中心意识\":0,\"方案长期可用性\":0,\"需求理解深度\":0,"
                + "\"成本意识\":0,\"资源优化能力\":0,\"效率效果平衡\":0,"
                + "\"流程规范性\":0,\"质量控制意识\":0,\"跨部门团队协调\":0,"
                + "\"人性化设计\":0,\"劳动安全风险意识\":0,\"多方利益平衡\":0,"
                + "\"绿色方案意识\":0,\"资源节约思维\":0,\"可持续发展考量\":0,"
                + "\"跨界创新思维\":0,\"问题重构能力\":0,\"方案独特性\":0},\n"
                + "  \"dimension_scores\": {\"直观性展示\":0,\"功能性\":0,\"使用价值导向\":0,"
                + "\"经济性\":0,\"工作过程导向\":0,\"社会接受度\":0,\"环保性\":0,\"创造性\":0},\n"
                + "  \"next_question\": \"若is_short_answer=true则为简短三段式引导；若false且题号>=3，优先基于用户上一答追问（40-130字）；若false且题号<=2，可给轻量新情境（50-120字）。禁止与历史题同壳重复\",\n"
                + "  \"target_dimension\": \"COMET一级指标名称\",\n"
                + "  \"task_type\": \"定向任务/程序任务/问题任务/未知任务/职业认同感/引导追问\",\n"
                + "  \"difficulty\": 1,\n"
                + "  \"should_end\": false,\n"
                + "  \"end_reason\": \"\",\n"
                + "  \"comet_level\": \"功能性能力\",\n"
                + "  \"contradiction_flag\": false,\n"
                + "  \"contradiction_note\": \"若contradiction_flag为true则填疑点摘要，否则空字符串\"\n"
                + "}";

            messages.add(Map.of("role", "system", "content", systemPrompt));

            String portraitSection = "";
            if (portraitContextBlock != null && !portraitContextBlock.trim().isEmpty()) {
                portraitSection = "\n【用户当前画像与知识图谱证据（硬约束）】\n"
                        + portraitContextBlock + "\n"
                        + "出题与评价须与上述已确认事实一致：不得默认用户拥有与画像冲突的经历、专业或岗位；若用户口述与画像冲突，以澄清追问为先。\n";
            }

            String userPrompt = String.format(
                "【当前已完成第%d题，需生成第%d题】\n\n"
                + "【完整历史问答】\n%s\n\n"
                + "【当前会话状态（8维得分、已覆盖维度、弱项、连续短答案次数）】\n%s\n"
                + "%s"
                + "【指令】\n"
                + "0. next_question 禁止输出「欢迎继续深度测评」「欢迎开始AI深度」等开场白（系统已单独展示），只写本题情境或追问正文\n"
                + "1. 先精读用户「最新一条」回答，在 evaluation 的「捕捉：」里写下可写入画像的事实颗粒（忌泛泛的「很努力」）；「捕捉」须可对应到用户原话中的措辞或选择，不得编造用户未说过的经历。\n"
                + "2. 先判断最新回答是否简短/无效(is_short_answer)，字数<50或含不知道/随便则为true\n"
                + "3. 若is_short_answer=true，根据sessionState中consecutive_short_answers值选择对应梯度引导策略：\n"
                + "   =1：三段式（肯定已有内容+指出1个补充点+一句短示例）\n"
                + "   =2：降难度（单一最简问+A/B选项）\n"
                + "   >=3：切换情境（换更简单的生活场景）\n"
                + "   注意：引导追问不计入新题序号，is_short_answer=true时题序不前进\n"
                + "4. 若is_short_answer=false：\n"
                + "   - 本题号>=3 时，next_question 必须是「追问式」：点名用户上一答中的具体名词/选择/角色，追问Why/How/取舍/协作之一；禁止再套「二选一大型任务」「又一道突发状况」若历史里已出现过同类。\n"
                + "   - 优先补足 sessionState 里 weak_dimensions 与尚未覆盖的维度，但一次只测一个维，不要一题问穿所有能力。\n"
                + "   - 按24个二级指标打分（0=无法评估），有证据才给分。\n"
                + "5. 最少%d题，当前已答完%d题；8维全部有分且方差<20可 should_end=true。\n"
                + "6. 题干里避免与【完整历史问答】中任意 question 高度同构（复制粘贴式重复）；用户已经详细说过的点不要原样再问一遍，应追问其未说的层次。",
                questionNumber - 1, questionNumber,
                historyJson, sessionStateJson,
                portraitSection,
                5, questionNumber - 1
            );

            messages.add(Map.of("role", "user", "content", userPrompt));

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", this.model);
            requestBody.put("messages", messages);
            requestBody.put("temperature", 0.4);
            requestBody.put("max_tokens", 2000);

            String response = callAIAPI(requestBody);
            JsonNode jsonNode = objectMapper.readTree(response);
            String content = jsonNode.path("choices").get(0).path("message").path("content").asText();

            log.info("智能出题AI响应(第{}题): {}", questionNumber,
                    content.length() > 300 ? content.substring(0, 300) + "..." : content);

            String jsonContent = extractJsonFromResponse(content);
            if (jsonContent != null) {
                return objectMapper.readValue(jsonContent, Map.class);
            }
            if (content.trim().startsWith("{")) {
                return objectMapper.readValue(content.trim(), Map.class);
            }

            log.warn("智能出题响应解析失败，使用降级方案");
            return buildFallbackSmartQuestion(questionNumber);

        } catch (Exception e) {
            log.error("智能出题失败", e);
            return buildFallbackSmartQuestion(questionNumber);
        }
    }

    /**
     * 智能出题降级方案（基于FALLBACK_QUESTIONS题库）
     */
    private Map<String, Object> buildFallbackSmartQuestion(int questionNumber) {
        Map<String, Object> result = new HashMap<>();
        result.put("is_short_answer", false);
        result.put("evaluation", "回答已记录，继续深入探索");
        result.put("positive_feedback", "继续保持，你做得很好！");

        // 24个二级指标默认得分
        Map<String, Integer> subScores = new LinkedHashMap<>();
        for (String s : new String[]{"成果表达清晰度","信息组织逻辑性","受众适配性",
                "任务目标实现度","技术方法运用正确性","结果完整性",
                "以客户用户为中心意识","方案长期可用性","需求理解深度",
                "成本意识","资源优化能力","效率效果平衡",
                "流程规范性","质量控制意识","跨部门团队协调",
                "人性化设计","劳动安全风险意识","多方利益平衡",
                "绿色方案意识","资源节约思维","可持续发展考量",
                "跨界创新思维","问题重构能力","方案独特性"}) {
            subScores.put(s, 0);
        }
        result.put("sub_scores", subScores);

        // 8维一级指标默认得分
        Map<String, Integer> scores = new LinkedHashMap<>();
        scores.put("直观性展示", questionNumber <= 2 ? 60 : 0);
        scores.put("功能性", questionNumber <= 2 ? 60 : 0);
        scores.put("使用价值导向", 0);
        scores.put("经济性", 0);
        scores.put("工作过程导向", 0);
        scores.put("社会接受度", 0);
        scores.put("环保性", 0);
        scores.put("创造性", 0);
        result.put("dimension_scores", scores);

        int idx = Math.min(questionNumber - 1, FALLBACK_QUESTIONS.length - 1);
        result.put("next_question", FALLBACK_QUESTIONS[idx]);
        result.put("target_dimension", getFallbackDimension(questionNumber));
        result.put("task_type", getFallbackTaskType(questionNumber));
        result.put("difficulty", questionNumber <= 2 ? 1 : questionNumber <= 4 ? 2 : 3);
        result.put("should_end", false);
        result.put("end_reason", "");
        result.put("comet_level", "功能性能力");
        result.put("contradiction_flag", false);
        result.put("contradiction_note", "");
        return result;
    }

    private String getFallbackDimension(int questionNumber) {
        String[] dims = {"直观性展示", "功能性", "工作过程导向", "使用价值导向",
                "经济性", "社会接受度", "环保性", "创造性"};
        return dims[(questionNumber - 1) % dims.length];
    }

    private String getFallbackTaskType(int questionNumber) {
        if (questionNumber <= 1) return "定向任务";
        if (questionNumber <= 2) return "程序任务";
        if (questionNumber <= 4) return "问题任务";
        if (questionNumber <= 7) return "未知任务";
        return "职业认同感";
    }

    /**
     * 生成最终COMET报告（重构版：24个二级指标→8个一级指标→能力层级）
     */
    public Map<String, Object> generateFinalReport(String historyJson, String sessionStateJson, String quickResult) {
        try {
            List<Map<String, String>> messages = new ArrayList<>();

            String systemPrompt = COMET_BASE_SYSTEM_PROMPT
                + "\n【任务】根据完整深度测评对话、24个二级指标累计得分，生成标准COMET职业能力报告。\n\n"
                + "【分档规则（写入报告前须自检，分数与文案须同向）】\n"
                + "0-39：证据不足或明显薄弱；40-59：有片段证据但不稳定；60-74：多次对话可重复验证的中等水平；75-89：有清晰案例与复盘支撑；90-100：仅当对话中有强证据且可引用原话片段，慎用高分。\n"
                + "大五/霍兰德同理：须说明依据来自措辞风格、选择倾向、自我评价中的哪些类型表述，禁止与对话整体基调相反。\n\n"
                + "【硬约束】下方【画像与知识图谱事实】【初测与画像原始JSON】为已确认用户档案：职业推荐、价值观总结、overall_summary 不得与其矛盾；若对话与档案冲突，须在 overall_summary 中点名「对话自述与档案不一致，建议核实」并采信档案侧事实描述推荐方向。\n\n"
                + "【报告生成规则】\n"
                + "1. sub_scores：综合所有题目的评分，取各二级指标的加权平均值（有数据的题目才计入）\n"
                + "2. radar_scores：每个一级指标 = 其3个二级指标的平均值\n"
                + "   直观性=(成果表达清晰度+信息组织逻辑性+受众适配性)/3\n"
                + "   功能性=(任务目标实现度+技术方法运用正确性+结果完整性)/3\n"
                + "   使用价值导向=(以客户用户为中心意识+方案长期可用性+需求理解深度)/3\n"
                + "   经济性=(成本意识+资源优化能力+效率效果平衡)/3\n"
                + "   工作过程导向=(流程规范性+质量控制意识+跨部门团队协调)/3\n"
                + "   社会接受度=(人性化设计+劳动安全风险意识+多方利益平衡)/3\n"
                + "   环保性=(绿色方案意识+资源节约思维+可持续发展考量)/3\n"
                + "   创造性=(跨界创新思维+问题重构能力+方案独特性)/3\n"
                + "3. comet_level判定：\n"
                + "   - KF≥60且KP<50 → 功能性能力\n"
                + "   - KF≥60且KP≥60且KC<50 → 过程性能力\n"
                + "   - KF≥60且KP≥60且KC≥60 → 整体化设计能力\n"
                + "   - 其他 → 名义能力\n"
                + "4. 优势指标：radar_scores中得分最高的2-3个\n"
                + "5. 短板指标：radar_scores中得分最低的2-3个，针对性给出学习建议\n"
                + "6. 职业认同感：基于第5题（职业认同感评价）的回答深入分析\n"
                + "7. 职业匹配：匹配度必须与radar_scores对应；career_recommendations 每条须含「理由」「匹配指标」「依据摘要」；理由须同时引用①对话可验证表现 ②【画像与图谱事实】至少一项；依据摘要为20-40字，说明引用了档案中哪类事实（如目标岗位/缺口技能）。"
                + "【强制】若【画像与知识图谱事实】或【初测与画像原始JSON】中出现非空的「目标岗位/targetCareer」，则 career_recommendations 第一条的「职业」必须与该目标一致（仅允许加括号补充细分方向，如「算法工程师（机器学习方向）」），禁止用其它主赛道岗位替换用户既定求职意向；其余条目可为相近或发展型岗位。\n"
                + "8. 技能差距：每个短板指标对应具体课程/书籍/实践建议\n"
                + "9. 【可追溯】evidence_items：至少3条、至多8条；每条含 seq(题号)、signal_type(措辞风格/选择倾向/自我陈述/情境应对等)、excerpt(用户原话或极短意译≤40字)、dimensions(涉及的COMET一级指标名数组)。不得编造未出现的原话。\n"
                + "10. radar_rationale：对八个COMET一级指标各给一句「如何从对话推出该分」；若某维证据不足须写「证据不足，分主要取自会话统计」。\n"
                + "11. 【可信度】禁止空泛奉承；无依据处写「证据不足」而非编造。\n"
                + "12. personality_analysis 必填 scores 同前，且须增加 per_dimension_rationale 对象：键为大五维度中文名，值为一句推断依据（含信号类型）。career_interests 的 summary 须说明霍兰德推断依据。\n"
                + "13. radar_scores 须与下方【8维累计得分统计】数值一致；若统计中某维已有非零累计均值，禁止在 radar_scores 中改为0。\n\n"
                + "【严格JSON输出，无markdown】:\n"
                + "{\n"
                + "  \"comet_level\": \"名义能力/功能性能力/过程性能力/整体化设计能力\",\n"
                + "  \"kf_score\": 0-100,\n"
                + "  \"kp_score\": 0-100,\n"
                + "  \"kc_score\": 0-100,\n"
                + "  \"sub_scores\": {24个二级指标得分},\n"
                + "  \"radar_scores\": {8个一级指标得分},\n"
                + "  \"strength_dimensions\": [\"优势指标1\",\"优势指标2\"],\n"
                + "  \"weak_dimensions\": [\"短板指标1\",\"短板指标2\"],\n"
                + "  \"personality_analysis\": {\n"
                + "    \"开放性\": 0-100,\n"
                + "    \"尽责性\": 0-100,\n"
                + "    \"外向性\": 0-100,\n"
                + "    \"宜人性\": 0-100,\n"
                + "    \"神经质\": 0-100,\n"
                + "    \"summary\": \"至少60字总述\",\n"
                + "    \"per_dimension_rationale\": {\"开放性\":\"一句\",\"尽责性\":\"一句\",\"外向性\":\"一句\",\"宜人性\":\"一句\",\"神经质\":\"一句\"}\n"
                + "  },\n"
                + "  \"career_interests\": {\n"
                + "    \"现实型(R)\": 0-100,\n"
                + "    \"研究型(I)\": 0-100,\n"
                + "    \"艺术型(A)\": 0-100,\n"
                + "    \"社会型(S)\": 0-100,\n"
                + "    \"企业型(E)\": 0-100,\n"
                + "    \"常规型(C)\": 0-100,\n"
                + "    \"summary\": \"至少50字霍兰德兴趣解读\"\n"
                + "  },\n"
                + "  \"skill_assessment\": {\n"
                + "    \"直观性展示\": 同radar值, ...,\n"
                + "    \"summary\": \"至少120字的COMET能力特征分析，含优势与短板解读\"\n"
                + "  },\n"
                + "  \"career_identity\": {\n"
                + "    \"identity_score\": 0-100,\n"
                + "    \"commitment_score\": 0-100,\n"
                + "    \"summary\": \"至少80字，分析职业认同感和职业承诺\"\n"
                + "  },\n"
                + "  \"career_recommendations\": [\n"
                + "    {\"职业\":\"名称\",\"匹配度\":\"xx%\",\"匹配指标\":[\"指标1\",\"指标2\"],\"依据摘要\":\"20-40字\",\"理由\":\"至少60字\"},\n"
                + "    {\"职业\":\"名称\",\"匹配度\":\"xx%\",\"匹配指标\":[\"指标1\",\"指标2\"],\"依据摘要\":\"\",\"理由\":\"\"},\n"
                + "    {\"职业\":\"名称\",\"匹配度\":\"xx%\",\"匹配指标\":[\"指标1\",\"指标2\"],\"依据摘要\":\"\",\"理由\":\"\"}\n"
                + "  ],\n"
                + "  \"skill_gap_analysis\": [\n"
                + "    {\"dimension\":\"短板指标名\",\"current_score\":0-100,\"target_score\":0-100,\"resources\":[\"课程/书籍/实践建议1\",\"建议2\"]},\n"
                + "    {\"dimension\":\"短板指标名\",\"current_score\":0-100,\"target_score\":0-100,\"resources\":[\"建议1\",\"建议2\"]}\n"
                + "  ],\n"
                + "  \"development_suggestions\": [\n"
                + "    \"KF功能性能力提升建议（至少50字）\",\n"
                + "    \"KP过程性能力提升建议（至少50字）\",\n"
                + "    \"KC整体化设计能力发展建议（至少50字）\",\n"
                + "    \"职业认同感与长期规划建议（至少50字）\"\n"
                + "  ],\n"
                + "  \"growth_trajectory\": \"至少100字，描述测评过程中能力变化轨迹\",\n"
                + "  \"values_summary\": \"至少100字，职业价值观和职业承诺分析\",\n"
                + "  \"overall_summary\": \"至少200字综合总结\",\n"
                + "  \"evidence_items\": [{\"seq\":1,\"signal_type\":\"\",\"excerpt\":\"\",\"dimensions\":[\"功能性\"]}],\n"
                + "  \"radar_rationale\": {\"直观性展示\":\"一句\",\"功能性\":\"一句\",\"使用价值导向\":\"一句\",\"经济性\":\"一句\",\"工作过程导向\":\"一句\",\"社会接受度\":\"一句\",\"环保性\":\"一句\",\"创造性\":\"一句\"}\n"
                + "}";

            messages.add(Map.of("role", "system", "content", systemPrompt));

            String portraitBlock = buildPortraitContextBlock(
                    quickResult != null && !quickResult.isEmpty() ? quickResult : "");
            String portraitSection = portraitBlock.isEmpty()
                    ? ""
                    : "【画像与知识图谱事实（职业推荐理由必须引用其中至少一项）】\n" + portraitBlock + "\n\n";

            String userPrompt = String.format(
                "【完整对话历史】\n%s\n\n"
                + "【8维累计得分统计（含24个二级指标原始评分）】\n%s\n\n"
                + "%s"
                + "【初测与画像原始JSON】\n%s\n\n"
                + "请按以上规则，综合全部数据生成完整COMET职业能力测评报告。"
                + "radar_scores、skill_assessment 中八个一级指标数值必须与【8维累计得分统计】一致；须同时输出 personality_analysis 与 career_interests。",
                historyJson, sessionStateJson,
                portraitSection,
                (quickResult != null && !quickResult.isEmpty()) ? quickResult : "无初测结果"
            );

            messages.add(Map.of("role", "user", "content", userPrompt));

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", this.model);
            requestBody.put("messages", messages);
            requestBody.put("temperature", 0.4);
            requestBody.put("max_tokens", 4000);

            String response = callAIAPI(requestBody);
            JsonNode jsonNode = objectMapper.readTree(response);
            String content = jsonNode.path("choices").get(0).path("message").path("content").asText();

            log.info("AI生成最终报告，长度: {}", content.length());

            String jsonContent = extractJsonFromResponse(content);
            if (jsonContent != null) {
                @SuppressWarnings("unchecked")
                Map<String, Object> parsed = objectMapper.readValue(jsonContent, Map.class);
                parsed.put("_report_source", "ai_live");
                return parsed;
            }
            if (content.trim().startsWith("{")) {
                @SuppressWarnings("unchecked")
                Map<String, Object> parsed = objectMapper.readValue(content.trim(), Map.class);
                parsed.put("_report_source", "ai_live");
                return parsed;
            }
            log.warn("最终报告解析失败，使用降级方案");
            return generateMockReport(quickResult);

        } catch (Exception e) {
            log.error("生成最终报告失败", e);
            return generateMockReport(quickResult);
        }
    }

    /**
     * 根据初测结果生成第一道COMET情境化题目（深度测评与初测挂钩）
     * 初测结果决定：情境行业领域 + 第一题任务偏向
     */
    public String generateFirstQuestionWithContext(String quickResult) {
        try {
            String careerType = extractCareerType(quickResult);
            int confidence = extractConfidence(quickResult);
            Map<String, String> graphHints = extractGraphHints(quickResult);
            String quickPotentialLine = "";
            try {
                @SuppressWarnings("unchecked")
                Map<String, Object> root = objectMapper.readValue(quickResult, Map.class);
                Object qpt = root.get("quickPotentialCareerTrack");
                if (qpt != null) {
                    quickPotentialLine = String.valueOf(qpt).trim();
                }
            } catch (Exception ignored) {
            }

            List<Map<String, String>> messages = new ArrayList<>();

            // 情境领域：优先与「目标岗位→职能维度」(careerType) 对齐；初测八类仅作补充参考
            String contextDomain;
            String contextHint;
            switch (careerType) {
                case "技术类":
                case "开发类":
                case "研发类":
                    contextDomain = "技术/研发";
                    contextHint = "情境偏向：软件开发、算法实现、系统设计与技术协作类任务（紧扣用户目标岗位时优先贴合该岗位常见情境）";
                    break;
                case "研究类":
                    contextDomain = "技术/研发";
                    contextHint = "情境偏向：问题建模、方案论证、实验验证或技术调研等研究型任务";
                    break;
                case "市场类":
                    contextDomain = "市场/运营";
                    contextHint = "情境偏向：活动策划、客户沟通、推广方案等市场任务";
                    break;
                case "设计类":
                    contextDomain = "设计/创意";
                    contextHint = "情境偏向：视觉设计、用户体验、创意方案等设计任务";
                    break;
                case "数据类":
                    contextDomain = "数据/分析";
                    contextHint = "情境偏向：数据分析、指标解读、可视化汇报等任务（若目标岗位为算法/开发，避免强行写成纯报表岗）";
                    break;
                case "管理类":
                    contextDomain = "管理/协调";
                    contextHint = "情境偏向：团队协调、项目推进、资源调配等管理任务";
                    break;
                case "运营类":
                    contextDomain = "市场/运营";
                    contextHint = "情境偏向：流程推进、跨部门协作、业务落地与复盘";
                    break;
                case "销售类":
                    contextDomain = "市场/客户";
                    contextHint = "情境偏向：客户需求沟通、方案推介与成交推动";
                    break;
                default:
                    contextDomain = "通用工作";
                    contextHint = "情境偏向：组织活动、汇报呈现、流程执行等通用任务";
            }

            String systemPrompt = COMET_BASE_SYSTEM_PROMPT
                + "\n【测评上下文（重要）】\n"
                + "用户的求职目标岗位（档案填写，为准）：" + graphHints.getOrDefault("targetCareer", "未提供") + "\n"
                + "用于情境设计的职能维度（通常由目标岗位推断）：" + careerType + "\n"
                + "初测潜能赛道（软实力参考，不得替代求职目标）："
                + (quickPotentialLine.isEmpty() ? "—" : quickPotentialLine)
                + "（置信度" + confidence + "%）\n"
                + "情境领域：" + contextDomain + "\n"
                + contextHint + "\n"
                + "专业背景：" + graphHints.getOrDefault("major", "") + "\n"
                + "学历（画像字段）：" + graphHints.getOrDefault("education", "") + "\n"
                + "教育背景（用户填写）：" + clipHint(graphHints.get("educationBackground"), 120) + "\n"
                + "实习/实践摘要：" + clipHint(graphHints.get("internshipExperience"), 120) + "\n"
                + "行业偏好：" + graphHints.getOrDefault("industryPreference", "") + "\n"
                + "优先补齐技能：" + graphHints.getOrDefault("gapSkills", "") + "\n"
                + "城市热门技能：" + graphHints.getOrDefault("cityHotSkills", "") + "\n\n"
                + "【当前任务：生成第1道题（定向任务，KF，但必须好答）】\n"
                + "要求：\n"
                + "1. 自然融入画像：若用户提供了目标岗位，题干须优先贴近该目标岗位的真实学习/项目/竞赛情境；至少出现「目标岗位名称」或「专业 / 缺口技能 / 初测潜能赛道」中任意一项的具体字眼，但不要写成简历填空。\n"
                + "2. 场景优先：课程大作业、比赛、社团、实习、兼职之一；避免一上来就是复杂企业级项目。\n"
                + "3. 可给两个很短的方向让用户二选一（各不超过14字），或直接一个开放式小问，二选一。\n"
                + "4. 只请用户用几句话讲真实经历（做了什么、结果如何），不要强制①②③分条。\n"
                + "5. 关联指标：直观性/展示、功能性（仅用于你内心打分，勿写出）。\n"
                + "6. 总字数70-130字，口语化。\n"
                + "7. 直接输出问题，不要任何前缀";

            messages.add(Map.of("role", "system", "content", systemPrompt));
            messages.add(Map.of("role", "user", "content",
                "请结合用户的求职目标岗位与职能维度（" + careerType + "），生成第1道COMET定向任务测评题"));

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", this.model);
            requestBody.put("messages", messages);
            requestBody.put("temperature", 0.7);
            requestBody.put("max_tokens", 1000);

            String response = callAIAPI(requestBody);
            JsonNode jsonNode = objectMapper.readTree(response);
            String content = jsonNode.path("choices").get(0).path("message").path("content").asText();
            String question = content == null ? "" : content.trim();

            // 若首题未命中画像关键词，则强制二次生成（专业/初测倾向也算命中，避免无图谱时反复重试）
            if (!containsAny(question,
                    graphHints.getOrDefault("targetCareer", ""),
                    graphHints.getOrDefault("gapSkills", ""),
                    graphHints.getOrDefault("cityHotSkills", ""),
                    graphHints.getOrDefault("major", ""),
                    graphHints.getOrDefault("education", ""),
                    graphHints.getOrDefault("industryPreference", ""),
                    clipHint(graphHints.get("educationBackground"), 80),
                    clipHint(graphHints.get("internshipExperience"), 80),
                    careerType)) {
                List<Map<String, String>> retryMessages = new ArrayList<>();
                retryMessages.add(Map.of("role", "system", "content", systemPrompt));
                retryMessages.add(Map.of("role", "user", "content",
                        "你上一个问题没有明显体现用户画像，请重写。须在问题中出现：目标岗位名称（若有）、专业、缺口技能、城市热门技能或初测潜能赛道中的至少一类关键词，且只输出一道题，保持简短好答。"));
                Map<String, Object> retryBody = new HashMap<>();
                retryBody.put("model", this.model);
                retryBody.put("messages", retryMessages);
                retryBody.put("temperature", 0.5);
                retryBody.put("max_tokens", 1000);
                String retryResp = callAIAPI(retryBody);
                JsonNode retryNode = objectMapper.readTree(retryResp);
                String retryQuestion = retryNode.path("choices").get(0).path("message").path("content").asText();
                if (retryQuestion != null && !retryQuestion.trim().isEmpty()) {
                    question = retryQuestion.trim();
                }
            }

            log.info("根据初测[{}]生成COMET第1题成功，长度: {}", careerType, question.length());
            return question;

        } catch (Exception e) {
            log.error("生成带上下文的第一个问题失败，降级", e);
            return generateFirstQuestion();
        }
    }
    
    /**
     * 构建带初测上下文的系统提示词
     */
    private String buildSystemPromptWithContext(String careerType, int confidence) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("你是一位专业的职业规划顾问，正在进行深度职业测评。\n\n");
        
        if (confidence > 0) {
            prompt.append("【初测结果】\n");
            prompt.append("- 职业倾向：").append(careerType).append("\n");
            prompt.append("- 置信度：").append(confidence).append("%\n\n");
        }
        
        // 根据不同职业类型，调整提问策略
        switch (careerType) {
            case "技术类":
                prompt.append("【提问策略】\n");
                prompt.append("- 重点探索：编程语言偏好、技术栈经验、项目经历\n");
                prompt.append("- 深入了解：技术学习习惯、解决问题的思路、技术深度\n");
                prompt.append("- 评估维度：技术能力、学习能力、创新思维\n");
                break;
            case "市场类":
                prompt.append("【提问策略】\n");
                prompt.append("- 重点探索：客户沟通经验、商务拓展能力、市场分析\n");
                prompt.append("- 深入了解：销售技巧、谈判经验、人际关系处理\n");
                prompt.append("- 评估维度：沟通能力、商业敏感度、说服力\n");
                break;
            case "设计类":
                prompt.append("【提问策略】\n");
                prompt.append("- 重点探索：设计工具使用、作品集、审美偏好\n");
                prompt.append("- 深入了解：设计理念、用户体验思考、创意来源\n");
                prompt.append("- 评估维度：审美能力、创造力、用户同理心\n");
                break;
            case "数据类":
                prompt.append("【提问策略】\n");
                prompt.append("- 重点探索：数据分析工具、统计知识、业务理解\n");
                prompt.append("- 深入了解：数据思维、洞察能力、可视化能力\n");
                prompt.append("- 评估维度：逻辑思维、数据敏感度、业务洞察\n");
                break;
            case "管理类":
                prompt.append("【提问策略】\n");
                prompt.append("- 重点探索：团队管理经验、项目协调能力、决策能力\n");
                prompt.append("- 深入了解：领导风格、冲突处理、目标管理\n");
                prompt.append("- 评估维度：领导力、协调能力、战略思维\n");
                break;
            default:
                prompt.append("【提问策略】\n");
                prompt.append("- 全面探索用户的兴趣、能力、经验和价值观\n");
                prompt.append("- 深入了解用户的职业目标和发展方向\n");
                break;
        }
        
        prompt.append("\n【提问要求】\n");
        prompt.append("1. 问题要开放式，引导用户详细描述\n");
        prompt.append("2. 问题要具体，避免过于宽泛\n");
        prompt.append("3. 问题要有针对性，基于初测结果深入探索\n");
        prompt.append("4. 问题要自然，像朋友聊天一样\n");
        
        return prompt.toString();
    }
    
    /**
     * 提取职业类型（须用 JSON 解析，避免 substring 在嵌套/空格场景下截错）
     */
    private String extractCareerType(String quickResult) {
        try {
            if (quickResult == null || quickResult.isBlank()) {
                return "综合发展";
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> root = objectMapper.readValue(quickResult, Map.class);
            Object tc = root.get("targetCareer");
            if (tc != null) {
                String job = String.valueOf(tc).trim();
                if (!job.isEmpty() && !"null".equalsIgnoreCase(job)) {
                    return AhpCareerHelper.inferCareerType(job);
                }
            }
            for (String key : new String[]{"careerType", "quickCareerType", "career_type"}) {
                Object ct = root.get(key);
                if (ct != null) {
                    String s = String.valueOf(ct).trim();
                    if (!s.isEmpty() && !"null".equalsIgnoreCase(s)) {
                        return s;
                    }
                }
            }
            Object qpt = root.get("quickPotentialCareerTrack");
            if (qpt != null) {
                String s = String.valueOf(qpt).trim();
                if (!s.isEmpty() && !"null".equalsIgnoreCase(s)) {
                    return s;
                }
            }
            return "综合发展";
        } catch (Exception e) {
            return "综合发展";
        }
    }
    
    /**
     * 提取置信度
     */
    private int extractConfidence(String quickResult) {
        try {
            if (quickResult == null || quickResult.isBlank()) {
                return 0;
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> root = objectMapper.readValue(quickResult, Map.class);
            Object c = root.get("confidence");
            if (c instanceof Number) {
                return Math.max(0, Math.min(100, ((Number) c).intValue()));
            }
            if (c != null) {
                return Math.max(0, Math.min(100, Integer.parseInt(String.valueOf(c).trim())));
            }
            return 0;
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * 从 quickResult 提取图谱画像提示信息（目标职业/专业/技能缺口等）
     */
    @SuppressWarnings("unchecked")
    private Map<String, String> extractGraphHints(String quickResult) {
        Map<String, String> hints = new HashMap<>();
        try {
            if (quickResult == null || quickResult.trim().isEmpty()) return hints;
            Map<String, Object> root = objectMapper.readValue(quickResult, Map.class);
            hints.put("targetCareer", String.valueOf(root.getOrDefault("targetCareer", "")));
            hints.put("major", String.valueOf(root.getOrDefault("major", "")));
            hints.put("education", String.valueOf(root.getOrDefault("education", "")));
            hints.put("educationBackground", String.valueOf(root.getOrDefault("educationBackground", "")));
            hints.put("internshipExperience", String.valueOf(root.getOrDefault("internshipExperience", "")));
            hints.put("industryPreference", String.valueOf(root.getOrDefault("industryPreference", "")));

            Object initPortrait = root.get("initialPortrait");
            if (initPortrait instanceof Map) {
                Map<String, Object> ip = (Map<String, Object>) initPortrait;
                Object ge = ip.get("graphEvidence");
                if (ge instanceof Map) {
                    Map<String, Object> graphEvidence = (Map<String, Object>) ge;
                    hints.put("gapSkills", joinTopNames(graphEvidence.get("gapSkills"), "skill", 3));
                    hints.put("cityHotSkills", joinTopNames(graphEvidence.get("cityHotSkills"), "name", 3));
                    hints.put("majorAdaptJobs", joinMajorAdaptJobs(graphEvidence.get("majorAdaptationPath"), 2));
                }
            }
            return hints;
        } catch (Exception e) {
            log.warn("提取图谱画像提示失败", e);
            return hints;
        }
    }

    @SuppressWarnings("unchecked")
    private String joinMajorAdaptJobs(Object listObj, int n) {
        try {
            if (!(listObj instanceof List)) {
                return "";
            }
            List<?> list = (List<?>) listObj;
            List<String> names = new ArrayList<>();
            for (Object item : list) {
                if (!(item instanceof Map)) {
                    continue;
                }
                Object j = ((Map<String, Object>) item).get("job");
                if (j != null && !String.valueOf(j).trim().isEmpty()) {
                    names.add(String.valueOf(j).trim());
                }
                if (names.size() >= n) {
                    break;
                }
            }
            return names.isEmpty() ? "" : String.join("、", names);
        } catch (Exception e) {
            return "";
        }
    }

    @SuppressWarnings("unchecked")
    private String joinTopNames(Object listObj, String key, int n) {
        try {
            if (!(listObj instanceof List)) return "";
            List<?> list = (List<?>) listObj;
            List<String> names = new ArrayList<>();
            for (Object item : list) {
                if (item instanceof Map) {
                    Object v = ((Map<String, Object>) item).get(key);
                    if (v != null && !String.valueOf(v).trim().isEmpty()) {
                        names.add(String.valueOf(v).trim());
                    }
                } else if (item != null && !String.valueOf(item).trim().isEmpty()) {
                    names.add(String.valueOf(item).trim());
                }
                if (names.size() >= n) break;
            }
            return String.join("、", names);
        } catch (Exception e) {
            return "";
        }
    }

    /** 写入提示词时截断，避免过长教育背景撑爆上下文 */
    private static String clipHint(Object o, int maxLen) {
        if (o == null) {
            return "";
        }
        String s = String.valueOf(o).trim();
        if (s.isEmpty() || "null".equalsIgnoreCase(s)) {
            return "";
        }
        return s.length() <= maxLen ? s : s.substring(0, maxLen) + "…";
    }

    private boolean containsAny(String text, String... hints) {
        if (text == null || text.trim().isEmpty()) return false;
        String t = text.trim();
        for (String h : hints) {
            if (h == null || h.trim().isEmpty()) continue;
            for (String token : h.split("[、,，\\s]+")) {
                if (token != null && token.trim().length() >= 2 && t.contains(token.trim())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 根据用户回答生成下一个问题 - 基于COMET理论递进
     */
    public String generateNextQuestion(String previousQuestion, String userAnswer, int questionNumber) {
        try {
            List<Map<String, String>> messages = new ArrayList<>();

            // 基于COMET能力层次递进的提示词
            String systemPrompt;
            if (questionNumber == 2) {
                systemPrompt = COMET_BASE_SYSTEM_PROMPT
                    + "\n【当前阶段】第2题 - 考查过程性能力(KP)\n"
                    + "根据用户的第1题回答，深入了解其工作过程知识和质量意识：\n"
                    + "- 聚焦指标：工作过程导向、使用价值/可持续性、经济性\n"
                    + "- 探索用户是否了解企业生产流程，是否具备质量意识\n"
                    + "- 情境：设置一个需要考虑流程和质量的工作场景\n"
                    + "- 直接输出问题，40-80字";
            } else if (questionNumber == 3) {
                systemPrompt = COMET_BASE_SYSTEM_PROMPT
                    + "\n【当前阶段】第3题 - 考查整体化设计能力(KC)之社会责任\n"
                    + "根据前两题的回答，探索用户的社会责任感和可持续发展意识：\n"
                    + "- 聚焦指标：社会接受度、环保性\n"
                    + "- 探索用户在完成工作任务时，是否考虑对他人和社会的影响\n"
                    + "- 情境：设置一个涉及多方利益的真实工作场景\n"
                    + "- 直接输出问题，40-80字";
            } else if (questionNumber == 4) {
                systemPrompt = COMET_BASE_SYSTEM_PROMPT
                    + "\n【当前阶段】第4题 - 考查整体化设计能力(KC)之创造性\n"
                    + "探索用户面对未知复杂任务时的创造性解决能力：\n"
                    + "- 聚焦指标：创造性、使用价值\n"
                    + "- 探索用户是否能突破常规，设计出创新性方案\n"
                    + "- 情境：设置一个前所未有、需要跨界思考的挑战场景\n"
                    + "- 直接输出问题，40-80字";
            } else {
                systemPrompt = COMET_BASE_SYSTEM_PROMPT
                    + "\n【当前阶段】第5题 - 职业认同感与职业承诺\n"
                    + "COMET理论特别关注职业认同感和职业承诺，与职业能力高度正相关：\n"
                    + "- 探索用户对所选职业方向的认同感和长期承诺\n"
                    + "- 了解用户的职业发展规划和学习意愿\n"
                    + "- 探索驱动用户持续成长的内在动力\n"
                    + "- 直接输出问题，40-80字";
            }

            messages.add(Map.of("role", "system", "content", systemPrompt));
            messages.add(Map.of("role", "assistant", "content", previousQuestion));
            messages.add(Map.of("role", "user", "content", userAnswer));
            messages.add(Map.of("role", "user", "content", "请根据我的回答，生成下一个有针对性的测评问题"));

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", this.model);
            requestBody.put("messages", messages);
            requestBody.put("temperature", 0.7);
            requestBody.put("max_tokens", 1500);

            String response = callAIAPI(requestBody);
            JsonNode jsonNode = objectMapper.readTree(response);
            String content = jsonNode.path("choices").get(0).path("message").path("content").asText();

            log.info("AI生成的下一个问题(第{}题，COMET层次): {}", questionNumber, content);
            return content;

        } catch (Exception e) {
            log.error("调用AI生成下一个问题失败，使用本地问题", e);
            return getFallbackQuestion(questionNumber);
        }
    }

    /**
     * 生成AI测评报告 - 优化提示词
     */
    public Map<String, Object> generateAssessmentReport(List<Map<String, Object>> dialogueHistory) {
        try {
            List<Map<String, String>> messages = new ArrayList<>();

            // 基于COMET理论的报告生成提示词
            String systemPrompt = COMET_BASE_SYSTEM_PROMPT
                + "\n【任务】根据用户在深度对话测评中的回答，生成基于COMET职业能力模型的专业测评报告。\n\n"
                + "**报告要求：**\n"
                + "1. 必须基于用户的实际回答进行分析，不要编造\n"
                + "2. 按照COMET三层能力模型评估用户当前能力水平\n"
                + "3. 按照8个能力指标分别评分，要有区分度\n"
                + "4. 职业推荐须多样化，包含不同能力层次适合的职业\n"
                + "5. 响应必须ONLY是JSON对象，不要任何markdown标记\n\n"
                + "**JSON格式要求（基于COMET模型）：**\n"
                + "{\n"
                + "  \"comet_level\": \"名义能力/功能性能力/过程性能力/整体化设计能力（根据用户表现评定）\",\n"
                + "  \"personality_analysis\": {\n"
                + "    \"开放性\": 数字(0-100),\n"
                + "    \"尽责性\": 数字(0-100),\n"
                + "    \"外向性\": 数字(0-100),\n"
                + "    \"宜人性\": 数字(0-100),\n"
                + "    \"神经质\": 数字(0-100),\n"
                + "    \"summary\": \"至少80字的性格分析总结\"\n"
                + "  },\n"
                + "  \"career_interests\": {\n"
                + "    \"现实型(R)\": 数字(0-100),\n"
                + "    \"研究型(I)\": 数字(0-100),\n"
                + "    \"艺术型(A)\": 数字(0-100),\n"
                + "    \"社会型(S)\": 数字(0-100),\n"
                + "    \"企业型(E)\": 数字(0-100),\n"
                + "    \"常规型(C)\": 数字(0-100),\n"
                + "    \"summary\": \"至少80字的职业兴趣分析\"\n"
                + "  },\n"
                + "  \"skill_assessment\": {\n"
                + "    \"直观性展示\": 数字(0-100),\n"
                + "    \"功能性\": 数字(0-100),\n"
                + "    \"使用价值导向\": 数字(0-100),\n"
                + "    \"经济性\": 数字(0-100),\n"
                + "    \"工作过程导向\": 数字(0-100),\n"
                + "    \"社会接受度\": 数字(0-100),\n"
                + "    \"环保性\": 数字(0-100),\n"
                + "    \"创造性\": 数字(0-100),\n"
                + "    \"summary\": \"至少80字的COMET8项能力指标分析，说明优势和提升方向\"\n"
                + "  },\n"
                + "  \"values_summary\": \"至少100字的职业价值观分析，包括职业认同感和职业承诺\",\n"
                + "  \"career_recommendations\": [\n"
                + "    {\"职业\": \"具体职业名称\", \"匹配度\": \"百分比\", \"理由\": \"至少50字，说明与COMET能力指标的匹配关系\"},\n"
                + "    {\"职业\": \"不同领域的职业\", \"匹配度\": \"百分比\", \"理由\": \"至少50字的详细推荐理由\"},\n"
                + "    {\"职业\": \"另一个不同领域的职业\", \"匹配度\": \"百分比\", \"理由\": \"至少50字的详细推荐理由\"}\n"
                + "  ],\n"
                + "  \"development_suggestions\": [\n"
                + "    \"至少40字：针对功能性能力(KF)的提升建议\",\n"
                + "    \"至少40字：针对过程性能力(KP)的提升建议\",\n"
                + "    \"至少40字：针对整体化设计能力(KC)的发展建议\",\n"
                + "    \"至少40字：职业认同感和长期发展规划建议\"\n"
                + "  ],\n"
                + "  \"overall_summary\": \"至少150字的综合总结，说明用户当前COMET能力层次、核心优势和发展路径\"\n"
                + "}";

            messages.add(Map.of(
                    "role", "system",
                    "content", systemPrompt
            ));

            // 添加对话历史
            for (Map<String, Object> dialogue : dialogueHistory) {
                if (dialogue.containsKey("ai_question")) {
                    messages.add(Map.of("role", "assistant", "content", dialogue.get("ai_question").toString()));
                }
                if (dialogue.containsKey("user_answer")) {
                    messages.add(Map.of("role", "user", "content", dialogue.get("user_answer").toString()));
                }
            }

            messages.add(Map.of("role", "user", "content", "请根据以上对话，生成详细且个性化的职业测评报告，确保每个summary字段都有足够的字数，内容要丰富详实。"));

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", this.model);
            requestBody.put("messages", messages);
            // 提高温度参数以增加多样性
            requestBody.put("temperature", 0.6);
            requestBody.put("max_tokens", 3000);

            String response = callAIAPI(requestBody);
            JsonNode jsonNode = objectMapper.readTree(response);

            String content = jsonNode.path("choices").get(0).path("message").path("content").asText();
            log.info("AI返回的内容长度: {}", content.length());
            log.info("AI返回内容前300字符: {}", content.length() > 300 ? content.substring(0, 300) + "..." : content);

            // 强制记录AI的完整响应
            if (content.length() < 1500) {
                log.warn("AI完整响应: {}", content);
            } else {
                log.warn("AI响应过长，记录前1500字符: {}", content.substring(0, 1500));
            }

            // 尝试多种方式解析JSON
            try {
                // 方法1: 直接尝试解析整个响应
                if (content.trim().startsWith("{") && content.trim().endsWith("}")) {
                    log.info("尝试直接解析整个响应为JSON");
                    Map<String, Object> result = objectMapper.readValue(content, Map.class);
                    log.info("直接解析成功！");
                    return result;
                }

                // 方法2: 提取JSON内容
                String jsonContent = extractJsonFromResponse(content);
                if (jsonContent != null) {
                    log.info("提取JSON内容成功，长度: {}", jsonContent.length());
                    Map<String, Object> result = objectMapper.readValue(jsonContent, Map.class);
                    log.info("提取JSON解析成功！");
                    return result;
                }

                // 方法3: 尝试修复常见JSON问题
                String fixedContent = fixCommonJsonIssues(content);
                if (fixedContent != null) {
                    log.info("尝试修复JSON格式问题");
                    Map<String, Object> result = objectMapper.readValue(fixedContent, Map.class);
                    log.info("修复JSON解析成功！");
                    return result;
                }

                // 如果所有方法都失败，记录警告并使用模拟报告
                log.error("所有JSON解析方法都失败，AI响应不是有效的JSON格式。响应内容: {}", content);
                return generateMockReportWithAnalysis(content, null);

            } catch (Exception e) {
                log.error("JSON解析异常: {}, AI响应: {}", e.getMessage(), content.length() > 500 ? content.substring(0, 500) + "..." : content);
                return generateMockReportWithAnalysis(content, null);
            }

        } catch (Exception e) {
            log.error("生成测评报告失败，使用模拟数据", e);
            return generateMockReport(null);
        }
    }

    /**
     * 降级问题（AI调用失败时使用）- 基于COMET理论框架
     */
    private String getFallbackQuestion(int questionNumber) {
        String[] questions = {
                // 第1题：功能性能力(KF) - 直观性/功能性指标
                "请描述一件你独立完成的工作任务，你是如何确保最终成果清晰、准确地呈现给他人的？",
                // 第2题：过程性能力(KP) - 工作过程导向/经济性指标
                "在完成一项复杂任务时，你如何把握工作流程中的关键节点，确保质量和效率的平衡？",
                // 第3题：整体化设计能力(KC) - 社会接受度/环保性指标
                "你做过的哪个工作成果，让你觉得不仅完成了任务，还对他人或更广泛的社会环境产生了积极影响？",
                // 第4题：整体化设计能力(KC) - 创造性指标
                "当你遇到一个没有现成方案的难题时，请分享你是如何突破常规思路找到解决方法的？",
                // 第5题：职业认同感与职业承诺
                "你对自己目前所从事或想从事的职业方向有多强的认同感？是什么让你愿意在这个方向上持续投入和成长？"
        };

        if (questionNumber >= 1 && questionNumber <= questions.length) {
            return questions[questionNumber - 1];
        }
        return "请结合一个具体的工作情境，分享你的应对方式和思考过程？";
    }

    private static final String[] MOCK_COMET_RADAR_KEYS = {
            "直观性展示", "功能性", "使用价值导向", "经济性",
            "工作过程导向", "社会接受度", "环保性", "创造性"
    };

    /**
     * 从初测/画像 JSON 中抽取用户明确填写或建像得到的目标岗位（用于降级报告与推荐对齐）。
     */
    @SuppressWarnings("unchecked")
    private String extractQuickTargetCareer(String quickResult) {
        if (quickResult == null || quickResult.trim().isEmpty()) {
            return null;
        }
        try {
            Map<String, Object> root = objectMapper.readValue(quickResult, Map.class);
            Object tc = root.get("targetCareer");
            if (tc != null) {
                String s = String.valueOf(tc).trim();
                if (!s.isEmpty()) {
                    return s;
                }
            }
            Object init = root.get("initialPortrait");
            if (init instanceof Map) {
                Object tc2 = ((Map<String, Object>) init).get("targetCareer");
                if (tc2 != null) {
                    String s = String.valueOf(tc2).trim();
                    if (!s.isEmpty()) {
                        return s;
                    }
                }
            }
        } catch (Exception e) {
            log.debug("extractQuickTargetCareer skip: {}", e.getMessage());
        }
        return null;
    }

    /**
     * 生成模拟报告（降级用）：结构与正式报告对齐，并明确标记非实时 AI。
     *
     * @param quickResultHint 初测/画像 JSON，用于把职业推荐与用户目标岗位对齐（可为 null）
     */
    private Map<String, Object> generateMockReport(String quickResultHint) {
        Map<String, Object> report = new HashMap<>();
        long timestamp = System.currentTimeMillis();
        int randomSeed = (int) (timestamp % 1000);
        String pinnedCareer = extractQuickTargetCareer(quickResultHint);

        Map<String, Object> radar = new LinkedHashMap<>();
        for (String k : MOCK_COMET_RADAR_KEYS) {
            radar.put(k, 48 + ((randomSeed + k.length()) % 35));
        }
        report.put("radar_scores", radar);

        Map<String, Object> personality = new LinkedHashMap<>();
        personality.put("开放性", Math.min(100, 55 + (randomSeed % 30)));
        personality.put("尽责性", Math.min(100, 58 + ((randomSeed + 3) % 28)));
        personality.put("外向性", Math.min(100, 52 + ((randomSeed + 5) % 32)));
        personality.put("宜人性", Math.min(100, 56 + ((randomSeed + 7) % 26)));
        personality.put("神经质", Math.min(100, 35 + ((randomSeed + 9) % 25)));
        personality.put("summary", "【占位】本次为系统降级生成的粗估人格画像，非实时大模型推断，仅供参考。");
        Map<String, String> pdr = new LinkedHashMap<>();
        for (String d : new String[]{"开放性", "尽责性", "外向性", "宜人性", "神经质"}) {
            pdr.put(d, "占位：未基于当次对话逐句分析");
        }
        personality.put("per_dimension_rationale", pdr);
        report.put("personality_analysis", personality);

        Map<String, Object> interests = new LinkedHashMap<>();
        interests.put("现实型(R)", 50 + (randomSeed % 30));
        interests.put("研究型(I)", 55 + ((randomSeed + 2) % 28));
        interests.put("艺术型(A)", 48 + ((randomSeed + 4) % 30));
        interests.put("社会型(S)", 52 + ((randomSeed + 6) % 28));
        interests.put("企业型(E)", 50 + ((randomSeed + 8) % 30));
        interests.put("常规型(C)", 48 + ((randomSeed + 10) % 30));
        interests.put("summary", "【占位】霍兰德分布为降级模板，请重新测评或检查 AI 服务。");
        report.put("career_interests", interests);

        Map<String, Object> skills = new LinkedHashMap<>();
        skills.putAll(radar);
        skills.put("summary", "【占位】COMET 八维为降级随机分，不代表你真实能力；请联网后重新生成报告。");
        report.put("skill_assessment", skills);

        report.put("values_summary", "【占位】价值观分析未调用实时模型生成。");

        String[][] careerOptions = {
                {"数据分析师", "产品经理", "项目经理"},
                {"后端开发工程师", "业务分析师", "技术顾问"},
                {"研发工程师", "算法工程师", "运维工程师"}
        };
        int careerSetIndex = randomSeed % careerOptions.length;
        List<Map<String, String>> careers = new ArrayList<>();
        java.util.LinkedHashSet<String> used = new java.util.LinkedHashSet<>();
        if (pinnedCareer != null && !pinnedCareer.isEmpty()) {
            Map<String, String> pin = new HashMap<>();
            pin.put("职业", pinnedCareer);
            pin.put("匹配度", (78 + ((randomSeed % 15))) + "%");
            pin.put("匹配指标", "画像目标岗位,功能性");
            pin.put("依据摘要", "来自初测/画像 JSON 的 targetCareer");
            pin.put("理由", "【系统占位】与您在个人画像中填写的目标岗位对齐；完整匹配请以 AI 报告恢复后为准。");
            careers.add(pin);
            used.add(pinnedCareer.trim());
        }
        for (int i = 0; i < 3; i++) {
            String career = careerOptions[careerSetIndex][i];
            if (used.contains(career)) {
                careerSetIndex = (careerSetIndex + 1) % careerOptions.length;
                career = careerOptions[careerSetIndex][i % 3];
            }
            if (pinnedCareer != null && (career.contains(pinnedCareer) || pinnedCareer.contains(career))) {
                continue;
            }
            used.add(career);
            int matchPercent = 68 + ((randomSeed + i * 17) % 22);
            Map<String, String> careerMap = new HashMap<>();
            careerMap.put("职业", career);
            careerMap.put("匹配度", matchPercent + "%");
            careerMap.put("匹配指标", "功能性,学习创新");
            careerMap.put("依据摘要", "占位：无对话证据");
            careerMap.put("理由", "【系统占位推荐】AI 报告解析失败时的模板职位，请在服务恢复后重新测评。");
            careers.add(careerMap);
            if (careers.size() >= 3) {
                break;
            }
        }
        report.put("career_recommendations", careers);

        report.put("development_suggestions", Arrays.asList(
                "【占位】请重新完成深度测评以获取个性化建议",
                "检查智谱 API 与网络后重试报告生成"));

        List<Map<String, Object>> evidence = new ArrayList<>();
        Map<String, Object> e1 = new LinkedHashMap<>();
        e1.put("seq", 0);
        e1.put("signal_type", "系统说明");
        e1.put("excerpt", "降级报告，无对话摘录");
        e1.put("dimensions", Collections.singletonList("功能性"));
        evidence.add(e1);
        report.put("evidence_items", evidence);

        Map<String, String> rr = new LinkedHashMap<>();
        for (String k : MOCK_COMET_RADAR_KEYS) {
            rr.put(k, "【占位】未基于对话推导");
        }
        report.put("radar_rationale", rr);

        report.put("overall_summary", "【重要】本报告为系统降级占位数据，非实时大模型生成，分数与推荐不具备测评效力。请检查 AI 服务后重新生成报告。");
        report.put("_report_source", "fallback_mock");
        report.put("_validation_warnings", Collections.singletonList("报告为降级模板，未使用本次对话的完整语义分析"));

        log.info("生成降级占位报告，种子值: {}", randomSeed);
        return report;
    }

    /**
     * 从AI响应中提取JSON内容
     */
    private String extractJsonFromResponse(String response) {
        if (response == null || response.trim().isEmpty()) {
            return null;
        }

        // 移除可能的Markdown代码块标记
        String cleaned = response.trim()
                .replaceAll("```json\\s*", "")
                .replaceAll("```JSON\\s*", "")
                .replaceAll("```\\s*$", "");

        // 查找JSON对象的开始和结束
        int start = cleaned.indexOf("{");
        int end = cleaned.lastIndexOf("}");

        if (start != -1 && end != -1 && end > start) {
            String jsonContent = cleaned.substring(start, end + 1);
            // 验证JSON格式的基本平衡
            if (isJsonBalanced(jsonContent)) {
                return jsonContent;
            }
        }

        return null;
    }

    /**
     * 修复常见的JSON格式问题
     */
    private String fixCommonJsonIssues(String content) {
        if (content == null || content.trim().isEmpty()) {
            return null;
        }

        String cleaned = content.trim();

        // 移除可能的解释性文字
        int jsonStart = cleaned.indexOf("{");
        int jsonEnd = cleaned.lastIndexOf("}");

        if (jsonStart != -1 && jsonEnd != -1 && jsonEnd > jsonStart) {
            cleaned = cleaned.substring(jsonStart, jsonEnd + 1);
        } else {
            return null;
        }

        // 修复常见问题
        cleaned = cleaned.replaceAll("'", "\""); // 单引号替换为双引号
        cleaned = cleaned.replaceAll("，", ","); // 中文逗号替换为英文逗号
        cleaned = cleaned.replaceAll("：", ":"); // 中文冒号替换为英文冒号

        // 验证修复后的JSON
        if (isJsonBalanced(cleaned)) {
            return cleaned;
        }

        return null;
    }

    /**
     * 检查JSON格式是否平衡
     */
    private boolean isJsonBalanced(String json) {
        int braceCount = 0;
        boolean inString = false;
        char prevChar = '\0';

        for (int i = 0; i < json.length(); i++) {
            char c = json.charAt(i);

            if (c == '"' && prevChar != '\\') {
                inString = !inString;
            }

            if (!inString) {
                if (c == '{') {
                    braceCount++;
                } else if (c == '}') {
                    braceCount--;
                }
            }

            prevChar = c;
        }

        return braceCount == 0 && !inString;
    }

    /**
     * 基于AI文本内容生成模拟报告（当JSON解析失败时使用）
     */
    private Map<String, Object> generateMockReportWithAnalysis(String aiContent, String quickResultHint) {
        Map<String, Object> report = new HashMap<>();

        // 记录时间戳，确保每次报告都有所不同
        long timestamp = System.currentTimeMillis();
        int hash = Math.abs(aiContent.hashCode()) % 100;
        String pinnedCareer = extractQuickTargetCareer(quickResultHint);

        // 性格分析（基于内容简单变化）
        Map<String, Object> personality = new HashMap<>();
        personality.put("开放性", 75 + (hash % 20));
        personality.put("尽责性", 70 + ((hash + 10) % 25));
        personality.put("外向性", 60 + ((hash + 20) % 30));
        personality.put("宜人性", 65 + ((hash + 30) % 25));
        personality.put("神经质", 35 + ((hash + 40) % 20));
        personality.put("summary", "基于对话内容分析，展现出独特的思维特点和职业倾向。");
        report.put("personality_analysis", personality);

        // 职业兴趣（动态生成）
        Map<String, Object> interests = new HashMap<>();
        interests.put("现实型(R)", 55 + ((hash + 5) % 35));
        interests.put("研究型(I)", 70 + ((hash + 15) % 25));
        interests.put("艺术型(A)", 65 + ((hash + 25) % 30));
        interests.put("社会型(S)", 70 + ((hash + 35) % 20));
        interests.put("企业型(E)", 75 + ((hash + 45) % 20));
        interests.put("常规型(C)", 50 + ((hash + 55) % 30));
        interests.put("summary", "职业兴趣呈现多元化特征，适合综合性发展路径。");
        report.put("career_interests", interests);

        // 技能评估（随机但合理的变化）
        Map<String, Object> skills = new HashMap<>();
        skills.put("逻辑分析", 75 + ((hash + 12) % 20));
        skills.put("问题解决", 80 + ((hash + 22) % 15));
        skills.put("学习能力", 85 + ((hash + 32) % 10));
        skills.put("沟通表达", 70 + ((hash + 42) % 25));
        skills.put("创新能力", 72 + ((hash + 52) % 18));
        skills.put("summary", "各项技能发展均衡，核心能力突出。");
        report.put("skill_assessment", skills);

        // 价值观（基于内容的变体）
        String[] valueSummaries = {
            "重视专业成长与工作生活平衡，追求有意义的工作内容。",
            "注重创新挑战与团队协作，重视持续学习和个人发展。",
            "追求稳定性和专业深度，同时关注工作环境与人际关系。",
            "重视成就认可与自主空间，偏好有挑战性的工作任务。"
        };
        report.put("values_summary", valueSummaries[hash % valueSummaries.length]);

        // 职业推荐（动态变化）
        String[][] careers = {
            {"数据分析师", "85%", "匹配你的分析能力和对数据的兴趣"},
            {"产品经理", "80%", "适合你的问题解决和跨团队协作潜力"},
            {"技术顾问", "75%", "结合你的专业知识和沟通能力"},
            {"项目管理", "78%", "发挥你的组织和协调能力"},
            {"系统架构师", "82%", "适合你的技术深度和系统思维"},
            {"业务分析师", "77%", "结合你的业务理解和分析能力"}
        };

        List<Map<String, String>> careerList = new ArrayList<>();
        java.util.HashSet<String> usedNames = new java.util.HashSet<>();
        if (pinnedCareer != null && !pinnedCareer.isEmpty()) {
            Map<String, String> pin = new HashMap<>();
            pin.put("职业", pinnedCareer);
            pin.put("匹配度", Math.min(95, 82 + (hash % 10)) + "%");
            pin.put("匹配指标", "画像目标岗位");
            pin.put("依据摘要", "初测/画像 targetCareer 与占位报告对齐");
            pin.put("理由", "您在画像中的目标岗位；当前为解析降级占位，建议恢复 AI 服务后重新生成正式报告。");
            careerList.add(pin);
            usedNames.add(pinnedCareer.trim());
        }
        for (int i = 0; i < 3; i++) {
            int careerIndex = (hash + i * 20) % careers.length;
            String name = careers[careerIndex][0];
            if (usedNames.contains(name)) {
                continue;
            }
            usedNames.add(name);
            Map<String, String> career = new HashMap<>();
            career.put("职业", name);
            career.put("匹配度", String.valueOf(Integer.parseInt(careers[careerIndex][1].replace("%", "")) + ((hash + i) % 10 - 5)) + "%");
            career.put("匹配指标", "分析占位");
            career.put("依据摘要", "降级模板推荐");
            career.put("理由", careers[careerIndex][2]);
            careerList.add(career);
            if (careerList.size() >= 3) {
                break;
            }
        }
        report.put("career_recommendations", careerList);

        // 发展建议（随机组合）
        String[] suggestions = {
            "深化专业技能，构建完整的知识体系",
            "参与实战项目，提升解决复杂问题的能力",
            "培养跨领域思维，增强综合竞争力",
            "加强人际网络建设，拓展职业发展机会",
            "持续关注行业趋势，保持技术敏感性",
            "提升沟通表达能力，增强团队协作效率"
        };

        List<String> developmentSuggestions = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            developmentSuggestions.add(suggestions[(hash + i * 15) % suggestions.length]);
        }
        report.put("development_suggestions", developmentSuggestions);

        // 综合总结
        String[] summaries = {
            "具备良好的职业发展潜力，建议聚焦技术与管理的结合发展，制定分阶段的学习计划。",
            "展现出多元化的发展潜力，适合在专业领域深耕的同时拓展综合能力。",
            "具有独特的职业特质，建议在擅长领域内寻求突破，同时保持开放的发展心态。"
        };
        report.put("overall_summary", "【注意】模型输出未通过严格 JSON 校验，本报告为系统根据片段拼装，非完整实时推断。" + summaries[hash % summaries.length]);

        Map<String, Object> radarPartial = new LinkedHashMap<>();
        for (String k : MOCK_COMET_RADAR_KEYS) {
            radarPartial.put(k, 52 + (Math.abs(hash + k.length() * 3) % 28));
        }
        report.put("radar_scores", radarPartial);

        report.put("_report_source", "fallback_partial");
        report.put("_validation_warnings", Collections.singletonList("JSON 解析失败后的降级拼装，职业匹配与分数仅供参考"));

        log.info("生成基于内容的模拟报告，时间戳: {}, 哈希: {}", timestamp, hash);

        return report;
    }
}