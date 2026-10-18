package com.course.c202312010708.coursedesign.service.agent;

import com.course.c202312010708.coursedesign.mapper.CareerSkillMapper;
import com.course.c202312010708.coursedesign.model.Career;
import com.course.c202312010708.coursedesign.model.Skill;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 职业规划 Agent 的工具集（tool-calling 的 function 定义）。
 * 大模型会根据用户意图自主决定调用哪个工具，实现多步推理。
 */
@Component
public class CareerTools {

    @Autowired
    private CareerSkillMapper careerSkillMapper;

    @Value("${ai.node.base-url:http://127.0.0.1:3000}")
    private String nodeBaseUrl;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newHttpClient();

    // ============ MySQL 工具 ============

    @Tool("搜索职业：按关键词模糊匹配返回职业列表（名称、行业、薪资、前景）")
    public String searchCareers(String keyword) {
        List<Career> list = careerSkillMapper.searchCareerByName(keyword);
        if (list == null || list.isEmpty()) {
            return "没有找到与「" + keyword + "」相关的职业，可尝试用 searchCareerVector 做语义搜索";
        }
        return list.stream()
                .map(c -> c.getCareer_name() + "｜行业:" + nvl(c.getIndustry())
                        + "｜薪资:" + nvl(c.getSalary_range())
                        + "｜前景:" + nvl(c.getDemand_trend()))
                .collect(Collectors.joining("\n"));
    }

    @Tool("查询某个职业的详细信息：描述、行业、薪资、前景，以及该职业所需的技能清单")
    public String getCareerDetail(String careerName) {
        List<Career> list = careerSkillMapper.searchCareerByName(careerName);
        if (list == null || list.isEmpty()) {
            return "没有找到职业「" + careerName + "」，可先用 searchCareers 或 searchCareerVector 搜索相近职业";
        }
        Career c = list.get(0);
        List<Skill> skills = careerSkillMapper.getSkillsByCareerIdWithImportance(c.getId());
        StringBuilder sb = new StringBuilder();
        sb.append("职业：").append(c.getCareer_name())
          .append("\n行业：").append(nvl(c.getIndustry()))
          .append("\n薪资：").append(nvl(c.getSalary_range()))
          .append("\n前景：").append(nvl(c.getDemand_trend()))
          .append("\n描述：").append(nvl(c.getDescription()));
        if (skills != null && !skills.isEmpty()) {
            sb.append("\n所需技能：").append(
                    skills.stream().map(Skill::getSkill_name).collect(Collectors.joining("、")));
        }
        return sb.toString();
    }

    @Tool("列出系统中全部职业名称")
    public String listAllCareers() {
        List<Career> list = careerSkillMapper.getAllCareerSkill();
        if (list == null || list.isEmpty()) {
            return "暂无职业数据";
        }
        return list.stream().map(Career::getCareer_name).distinct().collect(Collectors.joining("、"));
    }

    @Tool("查询某职业所需的核心技能清单（可用来做技能差距分析）")
    public String getCareerSkills(String careerName) {
        List<Career> list = careerSkillMapper.searchCareerByName(careerName);
        if (list == null || list.isEmpty()) {
            return "没有找到职业「" + careerName + "」";
        }
        List<Skill> skills = careerSkillMapper.getSkillsByCareerIdWithImportance(list.get(0).getId());
        if (skills == null || skills.isEmpty()) {
            return "职业「" + careerName + "」暂无技能关联数据";
        }
        return "「" + careerName + "」需要掌握的核心技能："
                + skills.stream().map(Skill::getSkill_name).collect(Collectors.joining("、"));
    }

    // ============ 混合检索 / 图谱工具（调用 Node 服务） ============

    @Tool("语义搜索职业/技能：输入自然语言，返回最相关的职业和技能（向量+关键词+知识图谱三路混合检索）")
    public String searchCareerVector(String query) {
        String body = callNode("/api/search/hybrid?q=" + encode(query) + "&k=8");
        JsonNode root = parse(body);
        if (root == null || !root.path("data").isArray()) {
            return "语义检索服务暂不可用，请改用 searchCareers 关键词搜索";
        }
        StringBuilder sb = new StringBuilder("语义检索结果（按相关度排序）：\n");
        for (JsonNode item : root.path("data")) {
            String type = item.path("type").asText();
            String name = item.path("name").asText();
            String label = "career".equals(type) ? "职业" : "skill".equals(type) ? "技能" : "资源";
            sb.append("- [").append(label).append("] ").append(name).append("\n");
        }
        return sb.toString();
    }

    @Tool("查询职业晋升/转岗路径：返回该职业的晋升方向和相关可转岗岗位（来自知识图谱）")
    public String getCareerPath(String careerName) {
        String body = callNode("/api/career/path-info?careerName=" + encode(careerName));
        JsonNode root = parse(body);
        if (root == null || root.path("code").asInt(-1) != 0) {
            return "知识图谱服务暂不可用，暂时无法查询「" + careerName + "」的晋升/转岗路径";
        }
        JsonNode data = root.path("data");
        StringBuilder sb = new StringBuilder("「" + careerName + "」的职业路径：\n");
        JsonNode prog = data.path("progression");
        if (prog.isArray() && prog.size() > 0) {
            sb.append("晋升方向：");
            sb.append(prog.findValues("career").stream()
                    .map(n -> n.asText()).distinct().limit(5).collect(Collectors.joining(" → ")));
            sb.append("\n");
        }
        JsonNode sw = data.path("switching");
        if (sw.isArray() && sw.size() > 0) {
            sb.append("可转岗方向：");
            sb.append(sw.findValues("career").stream()
                    .map(n -> n.asText()).distinct().limit(5).collect(Collectors.joining("、")));
            sb.append("\n");
        }
        if (sb.toString().endsWith("职业路径：\n")) {
            sb.append("图谱中暂无该职业的晋升/转岗路径数据");
        }
        return sb.toString();
    }

    // ============ 辅助方法 ============

    private String callNode(String path) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(nodeBaseUrl + path))
                    .timeout(Duration.ofSeconds(30))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            return response.body();
        } catch (Exception e) {
            return "";
        }
    }

    private JsonNode parse(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (Exception e) {
            return null;
        }
    }

    private String encode(String s) {
        try {
            return java.net.URLEncoder.encode(s == null ? "" : s, "UTF-8");
        } catch (Exception e) {
            return "";
        }
    }

    private String nvl(String s) {
        return s == null ? "" : s;
    }
}
