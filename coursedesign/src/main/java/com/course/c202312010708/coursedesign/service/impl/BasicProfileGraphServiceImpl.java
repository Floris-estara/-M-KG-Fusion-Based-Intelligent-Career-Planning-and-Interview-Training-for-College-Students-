package com.course.c202312010708.coursedesign.service.impl;

import com.course.c202312010708.coursedesign.model.User;
import com.course.c202312010708.coursedesign.model.UserDetail;
import com.course.c202312010708.coursedesign.model.UserPortrait;
import com.course.c202312010708.coursedesign.service.BasicProfileGraphService;
import com.course.c202312010708.coursedesign.service.UserCareerTimelineService;
import com.course.c202312010708.coursedesign.service.UserService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.*;

@Slf4j
@Service
public class BasicProfileGraphServiceImpl implements BasicProfileGraphService {
    private final UserService userService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final CloseableHttpClient httpClient = HttpClients.createDefault();

    @Value("${ai.node.base-url:http://127.0.0.1:3000}")
    private String nodeBaseUrl;

    @Autowired(required = false)
    private UserCareerTimelineService userCareerTimelineService;

    public BasicProfileGraphServiceImpl(UserService userService) {
        this.userService = userService;
    }

    @Override
    public Map<String, Object> generatePortraitFromBasicInfo(Integer userId) {
        User user = requireUser(userId);
        Map<String, Object> payload = buildPortraitInitPayload(user);
        if (payload == null) return error("用户基础信息不完整，无法生成初步画像");
        Map<String, Object> resp = postJson(nodeBaseUrl + "/api/portrait/init-basic", payload);
        try {
            if (userCareerTimelineService != null && num(resp.get("code"), 0) == 0) {
                Object d = resp.get("data");
                if (d instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> data = (Map<String, Object>) d;
                    userCareerTimelineService.onInitialPortraitSaved(userId, data);
                }
            }
        } catch (Exception ex) {
            log.warn("职业快照：初步画像回调失败 userId={}", userId, ex);
        }
        return resp;
    }

    @Override
    public Map<String, Object> getUserGraphPortrait(Integer userId) {
        requireUser(userId);
        return getJson(nodeBaseUrl + "/api/portrait/detail?userId=" + userId);
    }

    @Override
    public Map<String, Object> buildAssessmentContext(Integer userId) {
        User user = requireUser(userId);
        Map<String, Object> payload = buildPortraitInitPayload(user);
        if (payload == null) return fallback(user);

        Map<String, Object> portrait = data(getUserGraphPortrait(userId));
        if (portrait == null || portrait.isEmpty()) {
            Map<String, Object> genResp = generatePortraitFromBasicInfo(userId);
            if (num(genResp.get("code"), 0) != 0) {
                return fallback(user);
            }
            Map<String, Object> genData = data(genResp);
            if (genData != null && genData.get("initialPortrait") instanceof Map<?, ?> ipRaw) {
                @SuppressWarnings("unchecked")
                Map<String, Object> ip = (Map<String, Object>) ipRaw;
                @SuppressWarnings("unchecked")
                Map<String, Object> ge = ip.get("graphEvidence") instanceof Map<?, ?>
                        ? (Map<String, Object>) ip.get("graphEvidence")
                        : Collections.emptyMap();
                portrait = new LinkedHashMap<>(ge);
                Object bi = ip.get("basicInfo");
                if (bi instanceof Map<?, ?> biMap) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> basic = (Map<String, Object>) biMap;
                    portrait.put("target_career", basic.get("targetCareer"));
                }
                portrait.put("skill_gap_score", ge.get("skillGapScore"));
                portrait.put("skill_gap_level", ge.get("skillGapLevel"));
            } else {
                portrait = Collections.emptyMap();
            }
        }
        if (portrait == null || portrait.isEmpty()) {
            return fallback(user);
        }

        Map<String, Object> graphEvidence = evidence(portrait);
        enrichGapSkillsIfEmpty(graphEvidence, skills(payload.get("userSkills")));

        String fromPayload = s(payload.get("targetCareer"));
        String fromNodeRow = pick(s(portrait.get("target_career")), s(portrait.get("targetCareer")));
        String fromReport = extractTargetCareerFromNodePortraitRow(portrait);
        String mergedTargetCareer = pickBestNonPlaceholderTargetCareer(fromPayload, fromNodeRow, fromReport);
        if (blank(mergedTargetCareer)) {
            mergedTargetCareer = pick(fromPayload, fromNodeRow, fromReport);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("careerType", pick(s(payload.get("quickCareerType")), s(payload.get("targetCareer"))));
        result.put("targetCareer", mergedTargetCareer);
        result.put("major", s(payload.get("major")));
        result.put("education", s(payload.get("education")));
        result.put("industryPreference", user.getDetail() == null ? "" : safe(user.getDetail().getIndustry_preference()));
        result.put("confidence", confidence(portrait));
        result.put("source", "basic_profile_graph");
        result.put("graphEvidence", graphEvidence);
        return result;
    }

    private User requireUser(Integer userId) {
        if (userId == null || userId <= 0) throw new IllegalArgumentException("用户ID不能为空");
        User user = userService.selectUserAllInfo(userId);
        if (user == null) throw new IllegalArgumentException("用户不存在");
        return user;
    }

    private Map<String, Object> buildPortraitInitPayload(User user) {
        UserDetail d = user.getDetail();
        Map<String, Object> trait = trait(user.getPortrait());
        String careerType = pick(s(trait.get("quickCareerType")), s(trait.get("careerType")), s(trait.get("career_type")));
        String targetCareer = pick(s(trait.get("targetCareer")), s(trait.get("target_career")), careerName(careerType));
        try {
            UserPortrait pe = user.getPortrait();
            if (pe != null && (blank(targetCareer) || isWeakPlaceholderTargetCareer(targetCareer))) {
                String fromCa = extractTargetCareerFromInitialPortraitJson(pe.getComprehensive_analysis());
                if (!blank(fromCa) && !isWeakPlaceholderTargetCareer(fromCa)) {
                    targetCareer = fromCa.trim();
                }
            }
        } catch (Exception e) {
            log.debug("merge targetCareer from comprehensive_analysis skip: {}", e.getMessage());
        }
        String targetCity = pick(s(trait.get("targetCity")), s(trait.get("target_city")));
        String major = pick(s(trait.get("major")), major(d == null ? null : d.getEducation_background()));
        String education = pick(s(trait.get("education")), s(trait.get("education_level")), education(d == null ? null : d.getEducation_background()));
        Integer weeklyHours = num(trait.get("weeklyHours"), num(trait.get("weekly_hours"), 10));
        List<String> userSkills = skills(trait.get("userSkills") != null ? trait.get("userSkills") : trait.get("user_skills"));

        // 放宽约束：尽量生成可用初步画像，不因单个字段缺失直接失败
        if (blank(careerType)) {
            careerType = pick(safe(d == null ? null : d.getIndustry_preference()), "综合发展");
        }
        if (blank(targetCareer)) {
            targetCareer = careerName(careerType);
        }
        if (blank(targetCity)) {
            targetCity = "长沙";
        }
        if (blank(major)) {
            major = "通用专业";
        }
        if (blank(education)) {
            education = "本科";
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("userId", user.getUser_id());
        payload.put("quickCareerType", careerType);
        payload.put("targetCareer", targetCareer);
        payload.put("targetCity", targetCity);
        payload.put("major", major);
        payload.put("education", education);
        payload.put("weeklyHours", weeklyHours == null ? 10 : weeklyHours);
        payload.put("userSkills", userSkills);
        return payload;
    }

    private Map<String, Object> fallback(User user) {
        Map<String, Object> t = trait(user.getPortrait());
        UserDetail d = user.getDetail();
        Map<String, Object> r = new LinkedHashMap<>();
        String ct = pick(s(t.get("quickCareerType")), s(t.get("career_type")), "综合发展");
        r.put("careerType", ct);
        r.put("targetCareer", pick(s(t.get("targetCareer")), s(t.get("target_career")), careerName(ct)));
        r.put("major", major(d == null ? null : d.getEducation_background()));
        r.put("education", education(d == null ? null : d.getEducation_background()));
        r.put("industryPreference", d == null ? "" : safe(d.getIndustry_preference()));
        r.put("confidence", 55);
        r.put("source", "basic_profile_fallback");
        r.put("graphEvidence", Collections.emptyMap());
        return r;
    }

    private Map<String, Object> trait(UserPortrait portrait) {
        if (portrait == null || blank(portrait.getPersonality_trait())) return Collections.emptyMap();
        try {
            return objectMapper.readValue(portrait.getPersonality_trait(), new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            log.warn("解析personality_trait失败", e);
            return Collections.emptyMap();
        }
    }

    private Map<String, Object> evidence(Map<String, Object> p) {
        if (p == null) return Collections.emptyMap();
        Map<String, Object> e = new LinkedHashMap<>();
        Object skillGap = p.containsKey("skill_gap_score") ? p.get("skill_gap_score") : p.get("skillGapScore");
        e.put("skillGapScore", num(skillGap, 0));
        Object level = p.containsKey("skill_gap_level") ? p.get("skill_gap_level") : p.get("skillGapLevel");
        e.put("skillGapLevel", level == null ? "" : String.valueOf(level));
        Object tcs = p.get("target_career_skills_json") != null ? p.get("target_career_skills_json") : p.get("targetCareerSkills");
        e.put("targetCareerSkills", tcs instanceof List<?> ? tcs : Collections.emptyList());
        Object chs = p.get("city_hot_skills_json") != null ? p.get("city_hot_skills_json") : p.get("cityHotSkills");
        e.put("cityHotSkills", chs instanceof List<?> ? chs : Collections.emptyList());
        Object map = p.get("major_adaptation_path_json") != null ? p.get("major_adaptation_path_json") : p.get("majorAdaptationPath");
        e.put("majorAdaptationPath", map instanceof List<?> ? map : Collections.emptyList());
        Object gs = p.get("gapSkills");
        if (gs instanceof List<?>) {
            e.put("gapSkills", gs);
        }
        Object fb = p.get("usedFallback");
        if (fb != null) {
            e.put("usedFallback", fb);
        }
        return e;
    }

    /**
     * 与 Node 侧 graphEvidence.gapSkills 结构对齐，供 AI 测评 extractGraphHints 使用。
     */
    @SuppressWarnings("unchecked")
    private void enrichGapSkillsIfEmpty(Map<String, Object> graphEvidence, List<String> userSkills) {
        Object existing = graphEvidence.get("gapSkills");
        if (existing instanceof List<?> list && !list.isEmpty()) {
            return;
        }
        Object tcs = graphEvidence.get("targetCareerSkills");
        if (!(tcs instanceof List<?> skills)) {
            graphEvidence.put("gapSkills", Collections.emptyList());
            return;
        }
        Set<String> userSet = new HashSet<>();
        for (String u : userSkills) {
            if (!blank(u)) {
                userSet.add(u.trim().toLowerCase(Locale.ROOT));
            }
        }
        List<Map<String, Object>> gaps = new ArrayList<>();
        for (Object item : skills) {
            if (!(item instanceof Map<?, ?> m)) {
                continue;
            }
            Map<String, Object> mm = (Map<String, Object>) m;
            String name = pick(s(mm.get("name")), s(mm.get("skill")));
            if (blank(name)) {
                continue;
            }
            int w = num(mm.get("weight"), 70);
            boolean has = userSet.contains(name.toLowerCase(Locale.ROOT));
            if (!has) {
                Map<String, Object> g = new LinkedHashMap<>();
                g.put("skill", name);
                g.put("requiredWeight", w);
                g.put("hasSkill", false);
                g.put("gap", w);
                gaps.add(g);
            }
        }
        gaps.sort((a, b) -> Integer.compare(num(b.get("gap"), 0), num(a.get("gap"), 0)));
        graphEvidence.put("gapSkills", gaps);
    }

    private int confidence(Map<String, Object> portrait) {
        Integer gap = num(portrait == null ? null : portrait.get("skill_gap_score"),
                num(portrait == null ? null : portrait.get("skillGapScore"), 40));
        return Math.max(50, Math.min(95, 100 - gap));
    }

    private Map<String, Object> postJson(String url, Map<String, Object> payload) {
        try {
            HttpPost post = new HttpPost(url);
            post.setHeader("Content-Type", "application/json; charset=utf-8");
            post.setEntity(new StringEntity(objectMapper.writeValueAsString(payload), StandardCharsets.UTF_8));
            try (CloseableHttpResponse response = httpClient.execute(post)) {
                return parse(EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8));
            }
        } catch (Exception e) {
            log.error("调用画像服务失败", e);
            return error("画像服务调用失败: " + e.getMessage());
        }
    }

    private Map<String, Object> getJson(String url) {
        try {
            HttpGet get = new HttpGet(url);
            try (CloseableHttpResponse response = httpClient.execute(get)) {
                return parse(EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8));
            }
        } catch (Exception e) {
            log.error("查询画像详情失败", e);
            return error("画像详情查询失败: " + e.getMessage());
        }
    }

    private Map<String, Object> parse(String body) {
        try {
            return objectMapper.readValue(body, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            return error("响应解析失败");
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> data(Map<String, Object> response) {
        Object d = response == null ? null : response.get("data");
        return d instanceof Map ? (Map<String, Object>) d : null;
    }

    private List<String> skills(Object obj) {
        if (obj == null) return Collections.emptyList();
        List<String> out = new ArrayList<>();
        if (obj instanceof List<?>) {
            for (Object item : (List<?>) obj) if (!blank(s(item))) out.add(s(item).trim());
            return out;
        }
        for (String part : s(obj).split("[,，]")) if (!blank(part)) out.add(part.trim());
        return out;
    }

    private String major(String eduBg) {
        if (blank(eduBg)) return "";
        String[] arr = eduBg.split("\\|");
        return arr.length >= 3 ? safe(arr[2]) : "";
    }

    private String education(String eduBg) {
        if (blank(eduBg)) return "";
        return safe(eduBg.split("\\|")[0]);
    }

    /** Spring trait 里易残留图谱占位文案；若 Node/建像已写入真实岗位，应优先采用非占位值 */
    private boolean isWeakPlaceholderTargetCareer(String raw) {
        if (raw == null) {
            return true;
        }
        String t = raw.trim();
        if (t.isEmpty()) {
            return true;
        }
        return t.contains("综合发展") || "待补充".equals(t) || "不限".equals(t) || "暂无".equals(t);
    }

    /**
     * 从 comprehensive_analysis 等 JSON 中读取 initialPortrait.basicInfo.targetCareer（与 Node 落库结构一致）。
     */
    @SuppressWarnings("unchecked")
    private String extractTargetCareerFromInitialPortraitJson(String json) {
        if (json == null || !json.trim().startsWith("{")) {
            return "";
        }
        try {
            Map<String, Object> root = objectMapper.readValue(json.trim(), new TypeReference<Map<String, Object>>() {});
            Object ip = root.get("initialPortrait");
            if (ip instanceof Map<?, ?> ipMap) {
                @SuppressWarnings("unchecked")
                Map<String, Object> ipObj = (Map<String, Object>) ipMap;
                Object bi = ipObj.get("basicInfo");
                if (bi instanceof Map<?, ?>) {
                    Object tc = ((Map<String, Object>) bi).get("targetCareer");
                    if (tc != null && !blank(s(tc))) {
                        return s(tc).trim();
                    }
                }
                Object top = ipObj.get("targetCareer");
                if (top != null && !blank(s(top))) {
                    return s(top).trim();
                }
            }
        } catch (Exception e) {
            log.debug("extractTargetCareerFromInitialPortraitJson skip: {}", e.getMessage());
        }
        return "";
    }

    /**
     * Node user_graph_portrait 行：列 target_career + report_json.initialPortrait.basicInfo。
     */
    @SuppressWarnings("unchecked")
    private String extractTargetCareerFromNodePortraitRow(Map<String, Object> row) {
        if (row == null) {
            return "";
        }
        Object rj = row.get("report_json");
        if (rj instanceof Map<?, ?>) {
            Object init = ((Map<String, Object>) rj).get("initialPortrait");
            if (init instanceof Map<?, ?>) {
                Map<String, Object> ip = (Map<String, Object>) init;
                Object bi = ip.get("basicInfo");
                if (bi instanceof Map<?, ?>) {
                    Object tc = ((Map<String, Object>) bi).get("targetCareer");
                    if (tc != null && !blank(s(tc))) {
                        return s(tc).trim();
                    }
                }
                Object tc2 = ip.get("targetCareer");
                if (tc2 != null && !blank(s(tc2))) {
                    return s(tc2).trim();
                }
            }
        }
        return "";
    }

    /** 依次取第一个「非空且非占位」的意向岗位 */
    private String pickBestNonPlaceholderTargetCareer(String... candidates) {
        String weak = "";
        for (String c : candidates) {
            if (c == null) {
                continue;
            }
            String t = c.trim();
            if (t.isEmpty()) {
                continue;
            }
            if (!isWeakPlaceholderTargetCareer(t)) {
                return t;
            }
            if (weak.isEmpty()) {
                weak = t;
            }
        }
        return weak;
    }

    private String careerName(String ct) {
        if (blank(ct)) return "综合发展相关岗位";
        if (ct.contains("技术")) return "软件开发工程师";
        if (ct.contains("数据")) return "数据分析师";
        if (ct.contains("设计")) return "UI设计师";
        if (ct.contains("市场")) return "市场运营专员";
        if (ct.contains("管理")) return "项目管理专员";
        // 八类职轨仅为潜能叙事标签；此处映射为图谱检索用占位岗位名，与「目标职业人岗能力差异」结论无绑定关系（与 Node/前端兜底一致）
        return switch (ct) {
            case "研发类" -> "软件开发工程师";
            case "运营类" -> "业务运营专员";
            case "行政类" -> "行政专员";
            case "生产类" -> "生产工程师";
            case "顾问类" -> "咨询顾问";
            default -> ct + "相关岗位";
        };
    }

    private Map<String, Object> error(String msg) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("code", -1);
        r.put("msg", msg);
        return r;
    }

    private Integer num(Object v, Integer def) { try { return v == null ? def : Integer.parseInt(String.valueOf(v)); } catch (Exception e) { return def; } }
    private String s(Object v) { return v == null ? "" : String.valueOf(v); }
    private String safe(String v) { return v == null ? "" : v.trim(); }
    private boolean blank(String v) { return v == null || v.trim().isEmpty(); }
    private String pick(String... arr) { for (String s : arr) if (!blank(s)) return s.trim(); return ""; }
}
