// server.js - AI测评 & AI面试后端服务（支持智普 / DeepSeek 切换）
const express = require("express");
const cors = require("cors");
const axios = require("axios");
const multer = require("multer");
const pdfParseLib = require("pdf-parse");
const path = require("path");
const fs = require("fs");
const XLSX = require("xlsx");
const neo4j = require("neo4j-driver");
const mysql = require("mysql2/promise");
const graphUtils = require("./neo4j_graph_utils");
const skillGraphAuditMatch = require("./skill-graph-audit-match");
require("dotenv").config();

const SB_URL = process.env.SB_URL || "http://127.0.0.1:8080";
/** 与 Spring `app.node-service-key` 一致；Node 调 Spring 回写画像时放在请求头 X-Node-Service-Key */
const NODE_SERVICE_KEY = process.env.NODE_SERVICE_KEY || "YOUR-NODE-KEY";
const NEO4J_URI = process.env.NEO4J_URI || "bolt://localhost:7687";
const NEO4J_USER = process.env.NEO4J_USER || "neo4j";
const NEO4J_PASSWORD = process.env.NEO4J_PASSWORD || "neo4j123456";

const neo4jDriver = neo4j.driver(
  NEO4J_URI,
  neo4j.auth.basic(NEO4J_USER, NEO4J_PASSWORD)
);

const MYSQL_CONFIG = {
  host: process.env.MYSQL_HOST || 'YOUR-DB-HOST',
  port: Number(process.env.MYSQL_PORT || 43306),
  user: process.env.MYSQL_USER || '202312010708',
  password: process.env.MYSQL_PASSWORD || '',
  database: process.env.MYSQL_DATABASE || 'coursedesign202312010708',
  charset: 'utf8mb4'
};

let portraitTableReady = false;
const PDFParseCtor = pdfParseLib?.PDFParse || pdfParseLib?.default?.PDFParse || null;

async function ensurePortraitTable() {
  if (portraitTableReady) return;
  const conn = await mysql.createConnection(MYSQL_CONFIG);
  try {
    await conn.execute(`
      CREATE TABLE IF NOT EXISTS user_graph_portrait (
        id BIGINT PRIMARY KEY AUTO_INCREMENT,
        user_id INT NOT NULL,
        quick_career_type VARCHAR(64),
        target_career VARCHAR(128) NOT NULL,
        target_city VARCHAR(64) NOT NULL,
        major VARCHAR(128) NOT NULL,
        education VARCHAR(32) NOT NULL,
        weekly_hours INT NOT NULL DEFAULT 10,
        skill_gap_score INT DEFAULT 0,
        skill_gap_level VARCHAR(32),
        target_career_skills_json JSON,
        city_hot_skills_json JSON,
        major_adaptation_path_json JSON,
        risk_items_json JSON,
        action_plan_3m_json JSON,
        report_json JSON,
        status TINYINT NOT NULL DEFAULT 1,
        created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
        updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
        UNIQUE KEY uk_user_profile (user_id),
        INDEX idx_target_career (target_career),
        INDEX idx_target_city (target_city)
      ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
    `);
    portraitTableReady = true;
  } finally {
    await conn.end();
  }
}

async function savePortraitRecord(payload) {
  await ensurePortraitTable();
  const conn = await mysql.createConnection(MYSQL_CONFIG);
  try {
    await conn.execute(
      `
      INSERT INTO user_graph_portrait (
        user_id, quick_career_type, target_career, target_city, major, education, weekly_hours,
        skill_gap_score, skill_gap_level,
        target_career_skills_json, city_hot_skills_json, major_adaptation_path_json,
        risk_items_json, action_plan_3m_json, report_json, status
      ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1)
      ON DUPLICATE KEY UPDATE
        quick_career_type=VALUES(quick_career_type),
        target_career=VALUES(target_career),
        target_city=VALUES(target_city),
        major=VALUES(major),
        education=VALUES(education),
        weekly_hours=VALUES(weekly_hours),
        skill_gap_score=VALUES(skill_gap_score),
        skill_gap_level=VALUES(skill_gap_level),
        target_career_skills_json=VALUES(target_career_skills_json),
        city_hot_skills_json=VALUES(city_hot_skills_json),
        major_adaptation_path_json=VALUES(major_adaptation_path_json),
        risk_items_json=VALUES(risk_items_json),
        action_plan_3m_json=VALUES(action_plan_3m_json),
        report_json=VALUES(report_json),
        status=1
      `,
      [
        Number(payload.userId),
        payload.quickCareerType || null,
        payload.targetCareer,
        payload.targetCity || '',
        payload.major || '',
        payload.education || '',
        Number(payload.weeklyHours || 10),
        Number(payload.skillGapScore || 0),
        payload.skillGapLevel || '',
        JSON.stringify(payload.targetCareerSkills || []),
        JSON.stringify(payload.cityHotSkills || []),
        JSON.stringify(payload.majorAdaptationPath || []),
        JSON.stringify(payload.riskItems || []),
        JSON.stringify(payload.actionPlan3Months || []),
        payload.report ? JSON.stringify(payload.report) : null
      ]
    );
  } finally {
    await conn.end();
  }
}

const app = express();
app.use(cors());
app.use(express.json());
const upload = multer({
  storage: multer.memoryStorage(),
  limits: { fileSize: 8 * 1024 * 1024 }
});

// 当前使用的 AI 提供商：zhipu | deepseek（通过环境变量 AI_PROVIDER 切换）
const AI_PROVIDER = (process.env.AI_PROVIDER || "deepseek").toLowerCase();

// ========== 智普 AI 配置（保留原接口） ==========
const ZHIPU_API_KEY = process.env.ZHIPU_API_KEY || "";
const ZHIPU_API_URL = "https://open.bigmodel.cn/api/paas/v4/chat/completions";

/** 调用智普 AI（原接口保留） */
async function callZhipuAI(messages, temperature = 0.7, maxTokens = 800) {
  if (!ZHIPU_API_KEY) throw new Error("未配置 ZHIPU_API_KEY");
  try {
    const response = await axios.post(
      ZHIPU_API_URL,
      {
        model: "glm-4",
        messages: messages,
        temperature: temperature,
        max_tokens: maxTokens,
      },
      {
        headers: {
          "Authorization": `Bearer ${ZHIPU_API_KEY}`,
          "Content-Type": "application/json",
        },
      }
    );
    return response.data.choices[0].message.content;
  } catch (error) {
    console.error("[智普] 调用失败:", error.response?.data || error.message);
    throw new Error("智普AI服务暂时不可用");
  }
}

// ========== DeepSeek 配置（OpenAI 兼容接口） ==========
const DEEPSEEK_API_KEY = process.env.DEEPSEEK_API_KEY || "";
const DEEPSEEK_API_URL = "https://api.deepseek.com/v1/chat/completions";

/** 调用 DeepSeek AI */
async function callDeepSeekAI(messages, temperature = 0.7, maxTokens = 800) {
  if (!DEEPSEEK_API_KEY) throw new Error("未配置 DEEPSEEK_API_KEY，请在 .env 中设置 DEEPSEEK_API_KEY");
  try {
    const response = await axios.post(
      DEEPSEEK_API_URL,
      {
        model: process.env.DEEPSEEK_MODEL || "deepseek-v4-pro",
        messages: messages,
        temperature: temperature,
        max_tokens: maxTokens,
      },
      {
        headers: {
          "Authorization": `Bearer ${DEEPSEEK_API_KEY}`,
          "Content-Type": "application/json",
        },
        timeout: 60000,
      }
    );
    const content = response.data?.choices?.[0]?.message?.content;
    if (content == null) {
      console.error("[DeepSeek] 响应格式异常:", response.data);
      throw new Error("DeepSeek 返回内容为空");
    }
    return content;
  } catch (error) {
    const status = error.response?.status;
    const body = error.response?.data;
    const msg = body?.error?.message || body?.message || body?.error || error.message;
    console.error("[DeepSeek] 调用失败:", status, body || error.message);
    if (status === 401) throw new Error("DeepSeek API Key 无效或已过期，请检查 .env 中的 DEEPSEEK_API_KEY");
    if (status === 429) throw new Error("DeepSeek 请求过于频繁或余额不足，请稍后再试");
    throw new Error(msg || "DeepSeek 服务暂时不可用");
  }
}

/** 统一入口：根据 AI_PROVIDER 调用对应模型 */
async function callAI(messages, temperature = 0.7, maxTokens = 800) {
  if (AI_PROVIDER === "zhipu") return callZhipuAI(messages, temperature, maxTokens);
  if (AI_PROVIDER === "deepseek") return callDeepSeekAI(messages, temperature, maxTokens);
  throw new Error(`不支持的 AI_PROVIDER: ${AI_PROVIDER}，可选: zhipu | deepseek`);
}

const sessions = new Map();
const interviewSessions = new Map();

const INTERVIEW_SESSION_DIR = path.join(__dirname, "data", "interview_sessions");
function ensureInterviewSessionDir() {
  try {
    fs.mkdirSync(INTERVIEW_SESSION_DIR, { recursive: true });
  } catch (_) {}
}
function persistInterviewSessionToDisk(session) {
  if (!session?.sessionId) return;
  ensureInterviewSessionDir();
  try {
    const fp = path.join(INTERVIEW_SESSION_DIR, `${session.sessionId}.json`);
    const payload = {
      sessionId: session.sessionId,
      interviewType: session.interviewType,
      targetPosition: session.targetPosition,
      difficulty: session.difficulty,
      companyType: session.companyType,
      userId: session.userId,
      personality: session.personality,
      questionCount: session.questionCount,
      dialogueHistory: session.dialogueHistory,
      startTime:
        session.startTime instanceof Date
          ? session.startTime.toISOString()
          : session.startTime,
      resumeContextSummary: session.resumeContextSummary,
      useResumeContext: session.useResumeContext,
    };
    fs.writeFileSync(fp, JSON.stringify(payload), "utf8");
  } catch (e) {
    console.warn("[Interview] persist session failed", e.message);
  }
}
function loadInterviewSessionFromDisk(sessionId) {
  if (!sessionId) return null;
  ensureInterviewSessionDir();
  try {
    const fp = path.join(INTERVIEW_SESSION_DIR, `${sessionId}.json`);
    if (!fs.existsSync(fp)) return null;
    const o = JSON.parse(fs.readFileSync(fp, "utf8"));
    if (o.startTime) o.startTime = new Date(o.startTime);
    return o;
  } catch (e) {
    console.warn("[Interview] load session failed", e.message);
    return null;
  }
}

/**
 * 将不同人格模板的 JSON 统一为前端 UserAIInterviewReport 所需结构
 */
function buildFrontendInterviewReport(rawText) {
  let obj = null;
  if (typeof rawText === "string") {
    const m = rawText.match(/\{[\s\S]*\}/);
    if (m) {
      try {
        obj = JSON.parse(m[0]);
      } catch (_) {
        obj = null;
      }
    }
  } else if (rawText && typeof rawText === "object") {
    obj = rawText;
  }
  const num = (v, d) => {
    const n = Number(v);
    return Number.isFinite(n) ? Math.max(0, Math.min(100, n)) : d;
  };
  const pickArr = (a) => (Array.isArray(a) ? a.filter(Boolean).map(String) : []);
  if (!obj) {
    return {
      totalScore: 72,
      communicationScore: 72,
      technicalScore: 72,
      logicScore: 72,
      strengths: ["已完成本次 AI 模拟面试"],
      weaknesses: ["报告解析失败，以下为兜底展示"],
      overallFeedback:
        typeof rawText === "string"
          ? rawText.slice(0, 1200)
          : "未能解析结构化报告，请稍后重试或联系管理员。",
      suggestions: ["复盘面试录音/记录", "针对薄弱项补充项目经历", "再次模拟巩固表达"],
    };
  }
  const strengths = pickArr(obj.strengths).length
    ? pickArr(obj.strengths)
    : pickArr(obj.highlights).length
      ? pickArr(obj.highlights)
      : ["面试参与完整"];
  const weaknesses = pickArr(obj.weaknesses).length
    ? pickArr(obj.weaknesses)
    : pickArr(obj.weaknessesToImprove).length
      ? pickArr(obj.weaknessesToImprove)
      : pickArr(obj.improvementAreas).length
        ? pickArr(obj.improvementAreas)
        : pickArr(obj.problems).length
          ? pickArr(obj.problems)
          : pickArr(obj.criticalWeaknesses).length
            ? pickArr(obj.criticalWeaknesses)
            : ["可继续加强岗位相关深度"];
  const suggestions = pickArr(obj.suggestions).length
    ? pickArr(obj.suggestions)
    : pickArr(obj.learningSuggestions).length
      ? pickArr(obj.learningSuggestions)
      : pickArr(obj.detailedSuggestions).length
        ? pickArr(obj.detailedSuggestions)
        : pickArr(obj.quantifiedSuggestions).length
          ? pickArr(obj.quantifiedSuggestions)
          : ["结合岗位 JD 做针对性练习"];
  const overallFeedback = String(
    obj.overallFeedback ||
      obj.encouragement ||
      obj.professionalAssessment ||
      obj.conclusion ||
      obj.nextSteps ||
      obj.gapAnalysis ||
      obj.growthPotential ||
      ""
  ).trim();
  return {
    totalScore: num(obj.totalScore, 75),
    communicationScore: num(obj.communicationScore, 75),
    technicalScore: num(obj.technicalScore, 75),
    logicScore: num(obj.logicScore, 75),
    strengths: strengths.length ? strengths : ["表达积极"],
    weaknesses: weaknesses.length ? weaknesses : ["仍有提升空间"],
    overallFeedback:
      overallFeedback ||
      (suggestions.length ? suggestions.join("；") : "详见分项评分与建议。"),
    suggestions: suggestions.length ? suggestions : ["保持练习节奏"],
  };
}

function toNumberSafe(value) {
  if (value == null) return 0;
  if (typeof value === "number") return value;
  if (typeof value?.toNumber === "function") return value.toNumber();
  const n = Number(value);
  return Number.isFinite(n) ? n : 0;
}

/** 职业晋升/换岗边的可读解释（结合 Neo4j reason、weight；可选血缘链路） */
function buildCareerPathExplain(fromCareer, toCareer, weight, reason, kind, chain) {
  const from = String(fromCareer || "当前职业").trim();
  const to = String(toCareer || "").trim();
  const w = Math.min(100, Math.max(0, Math.round(toNumberSafe(weight))));
  const r = String(reason || "").trim();
  const conf = w >= 85 ? "较高" : w >= 70 ? "中等" : "参考级";
  let basis = "";
  const chainArr = Array.isArray(chain) ? chain : null;
  const chainStr =
    chainArr && chainArr.length
      ? chainArr
          .map((x) => String(x || "").trim())
          .filter(Boolean)
          .join(" -> ")
      : `${from} -> ${to}`;
  if (kind === "vertical") {
    basis =
      r === "vertical-growth"
        ? "知识图谱将该边标注为「垂直成长」：在同一技术或业务主线上持续积累项目深度、影响力或带队经验后，可过渡至更高阶角色。"
        : `图谱边属性 reason=${r || "vertical-growth"}，表示职业发展主轴上的进阶方向（非跨赛道跳转）。`;
  } else {
    basis =
      r === "skill-overlap-transfer"
        ? "换岗路径依据「技能重叠与可迁移任务场景」建模：目标方向与当前职业在硬技能栈或协作链路上有部分重合，转型相对平滑。"
        : `图谱边属性 reason=${r || "skill-overlap-transfer"}，表示可迁移能力组合与相近工作情境。`;
  }
  const subject =
    chainArr && chainArr.length
      ? `从「${chainStr}」`
      : `从「${from}」到「${to}」`;
  return `${subject}：${basis} 路径权重 ${w}%（置信度${conf}，仅供规划参考）。`;
}

function scoreToLevel(score) {
  if (score >= 85) return "优秀";
  if (score >= 70) return "良好";
  if (score >= 55) return "中等";
  return "待提升";
}

async function buildGraphEvidence(params) {
  const {
    targetCareer,
    targetCity,
    major,
    topN = 8,
    userSkills = []
  } = params || {};

  const safeTopN = Math.max(3, Math.min(12, Number(topN) || 8));
  const fallbackEvidence = buildFallbackGraphEvidence({
    targetCareer,
    targetCity,
    major,
    userSkills,
    topN: safeTopN
  });

  let session = null;
  try {
    session = neo4jDriver.session({ defaultAccessMode: neo4j.session.READ });

    const targetJob = await graphUtils.resolveTargetJobName(
      session,
      targetCareer || ""
    );
    const resolvedCity = await graphUtils.resolveCityName(session, targetCity || "");
    const resolvedMajor = await graphUtils.resolveMajorName(session, major || "");

    const jobSkillRes = await session.run(
      `MATCH (j:Job {name: $job})-[r:REQUIRES_SKILL]->(:SkillTag)-[:MAPS_TO]->(s:Skill)
       RETURN s.name AS skill, coalesce(r.weight, 70) AS weight, 'Job-REQUIRES_SKILL' AS source`,
      { job: targetJob }
    );

    const careerViaJobRes = await session.run(
      `MATCH (c:Career)-[:ALIGNS_WITH]->(j:Job {name: $job})
       RETURN c.name AS career
       LIMIT 1`,
      { job: targetJob }
    );
    const linkedCareer = careerViaJobRes.records[0]?.get("career") || targetCareer || targetJob;

    const careerRequireRes = await session.run(
      `MATCH (c:Career {name: $career})-[r1:REQUIRES]->(s1:Skill)
       RETURN s1.name AS skill, coalesce(r1.importance, 70) AS weight, 'Career-REQUIRES' AS source`,
      { career: linkedCareer }
    );

    const careerAlignRes = await session.run(
      `MATCH (c:Career {name: $career})-[:ALIGNS_WITH]->(:Job)-[r2:REQUIRES_SKILL]->(:SkillTag)-[:MAPS_TO]->(s2:Skill)
       RETURN s2.name AS skill, coalesce(r2.weight, 65) AS weight, 'Career-ALIGNS_WITH-Job' AS source`,
      { career: linkedCareer }
    );

    const citySkillsRes = await session.run(
      `MATCH (city:City {name: $city})<-[r:IN_CITY]-(j:Job)-[rs:REQUIRES_SKILL]->(:SkillTag)-[:MAPS_TO]->(s:Skill)
       RETURN s.name AS skill, count(*) AS demandCount, avg(coalesce(rs.weight, 60)) AS avgWeight
       ORDER BY demandCount DESC, avgWeight DESC
       LIMIT $topN`,
      { city: resolvedCity || "", topN: neo4j.int(safeTopN) }
    );

    const majorPathRes = await session.run(
      `MATCH (m:Major {name: $major})<-[rm:REQUIRES_MAJOR]-(j:Job)
       OPTIONAL MATCH (j)-[rs:REQUIRES_SKILL]->(:SkillTag)-[:MAPS_TO]->(s:Skill)
       RETURN j.name AS job, count(DISTINCT s) AS skillCoverage, avg(coalesce(rs.weight, 60)) AS avgSkillWeight
       ORDER BY skillCoverage DESC, avgSkillWeight DESC
       LIMIT 5`,
      { major: resolvedMajor || "" }
    );

    const cityHotQualitiesRes = await session.run(
      `MATCH (city:City {name: $city})<-[r:HOT_QUALITY]-(q:Quality)
       RETURN q.name AS quality, coalesce(r.weight, 60) AS weight
       ORDER BY weight DESC LIMIT 5`,
      { city: resolvedCity || "" }
    );

    // 多跳路径：用于“发展潜力/路径链”证据，避免只返回一跳关系导致证据链不可核验
    const verticalPathRes = await session.run(
      `MATCH p=(c:Career {name: $career})-[:NEXT_ROLE*1..3]->(n:Career)
       WITH n, p, relationships(p) AS rels, nodes(p) AS ns
       WITH n,
            reduce(sumW=0.0, r IN rels | sumW + toFloat(coalesce(r.weight, 70))) AS sumW,
            toFloat(size(rels)) AS relCount,
            coalesce(last(rels).reason, '') AS reason,
            [x IN ns | x.name] AS chain
       RETURN n.name AS career,
              toInteger(round(sumW / relCount)) AS weight,
              reason,
              chain
       ORDER BY weight DESC, career
       LIMIT 12`,
      { career: linkedCareer }
    );

    const switchPathRes = await session.run(
      `MATCH p=(c:Career {name: $career})-[:CAN_SWITCH_TO*1..3]->(n:Career)
       WITH n, p, relationships(p) AS rels, nodes(p) AS ns
       WITH n,
            reduce(sumW=0.0, r IN rels | sumW + toFloat(coalesce(r.weight, 65))) AS sumW,
            toFloat(size(rels)) AS relCount,
            coalesce(last(rels).reason, '') AS reason,
            [x IN ns | x.name] AS chain
       RETURN n.name AS career,
              toInteger(round(sumW / relCount)) AS weight,
              reason,
              chain
       ORDER BY weight DESC, career
       LIMIT 12`,
      { career: linkedCareer }
    );

    const mergedCareerSkillMap = new Map();
    [...jobSkillRes.records, ...careerRequireRes.records, ...careerAlignRes.records].forEach(r => {
      const name = r.get("skill");
      if (!name) return;
      const weight = toNumberSafe(r.get("weight"));
      const source = r.get("source");
      if (!mergedCareerSkillMap.has(name)) {
        mergedCareerSkillMap.set(name, { name, weight, evidence: [source] });
      } else {
        const prev = mergedCareerSkillMap.get(name);
        prev.weight = Math.max(prev.weight, weight);
        if (!prev.evidence.includes(source)) prev.evidence.push(source);
      }
    });

    const targetCareerSkills = [...mergedCareerSkillMap.values()]
      .sort((a, b) => b.weight - a.weight)
      .slice(0, safeTopN);

    const cityHotSkills = citySkillsRes.records.map(r => ({
      name: r.get("skill"),
      demandCount: toNumberSafe(r.get("demandCount")),
      avgWeight: Number(toNumberSafe(r.get("avgWeight")).toFixed(2))
    }));

    const majorPath = majorPathRes.records.map(r => ({
      job: r.get("job"),
      skillCoverage: toNumberSafe(r.get("skillCoverage")),
      avgSkillWeight: Number(toNumberSafe(r.get("avgSkillWeight")).toFixed(2))
    }));

    const cityHotQualities = cityHotQualitiesRes.records.map(r => ({
      name: r.get("quality"),
      weight: toNumberSafe(r.get("weight"))
    }));

    const verticalPaths = verticalPathRes.records.map(r => {
      const chain = r.get("chain") || [linkedCareer, r.get("career")];
      const hopCount = Array.isArray(chain) ? Math.max(1, chain.length - 1) : 1;
      return {
        career: r.get("career"),
        weight: toNumberSafe(r.get("weight")),
        reason: r.get("reason") || "vertical-growth",
        chain,
        hopCount
      };
    });

    const switchPaths = switchPathRes.records.map(r => {
      const chain = r.get("chain") || [linkedCareer, r.get("career")];
      const hopCount = Array.isArray(chain) ? Math.max(1, chain.length - 1) : 1;
      return {
        career: r.get("career"),
        weight: toNumberSafe(r.get("weight")),
        reason: r.get("reason") || "skill-overlap-transfer",
        chain,
        hopCount
      };
    });

    const userSkillSet = new Set((userSkills || []).map(s => String(s || "").trim()).filter(Boolean));
    const gapSkills = targetCareerSkills.map(s => ({
      skill: s.name,
      requiredWeight: s.weight,
      hasSkill: userSkillSet.has(s.name),
      gap: userSkillSet.has(s.name) ? 0 : s.weight
    }));

    const totalRequired = gapSkills.reduce((sum, s) => sum + s.requiredWeight, 0) || 1;
    const totalGap = gapSkills.reduce((sum, s) => sum + s.gap, 0);
    const skillGapScore = Math.min(100, Math.round((totalGap / totalRequired) * 100));

    return {
      targetJob,
      linkedCareer,
      targetCareerSkills,
      cityHotSkills,
      majorAdaptationPath: majorPath,
      cityHotQualities,
      careerProgressionPaths: verticalPaths,
      careerSwitchPaths: switchPaths,
      skillGapScore,
      skillGapLevel: scoreToLevel(100 - skillGapScore),
      gapSkills: gapSkills.filter(s => !s.hasSkill).sort((a, b) => b.gap - a.gap).slice(0, safeTopN),
      usedFallback: false,
      graphMatchHints: {
        userTargetCareer: targetCareer,
        resolvedJobName: targetJob,
        userCityInput: targetCity,
        resolvedCityName: resolvedCity,
        userMajorInput: major,
        resolvedMajorName: resolvedMajor
      }
    };
  } catch (error) {
    console.warn('[GraphRAG] Neo4j unavailable, using fallback evidence:', error.message);
    return fallbackEvidence;
  } finally {
    if (session) await session.close();
  }
}

function buildFallbackGraphEvidence(params) {
  const { targetCareer, targetCity, major, userSkills = [], topN = 8 } = params || {};
  const normalizedSkills = (userSkills || []).map(s => String(s || '').trim()).filter(Boolean);
  const guessedSkills = [
    ...normalizedSkills,
    '沟通表达',
    '问题解决',
    '团队协作',
    targetCareer && targetCareer.includes('开发') ? 'Java' : '行业基础能力',
    targetCareer && targetCareer.includes('开发') ? '数据库' : '岗位通用技能'
  ].filter(Boolean);

  const uniqueSkills = [...new Set(guessedSkills)].slice(0, Math.max(3, Math.min(12, Number(topN) || 8)));
  const targetCareerSkills = uniqueSkills.map((name, idx) => ({
    name,
    weight: Math.max(55, 80 - idx * 5),
    evidence: ['Fallback-Heuristic']
  }));

  const cityHotSkills = uniqueSkills.slice(0, 4).map((name, idx) => ({
    name,
    demandCount: Math.max(3, 8 - idx),
    avgWeight: Math.max(55, 75 - idx * 4)
  }));

  const majorAdaptationPath = [{
    job: targetCareer || '目标岗位',
    skillCoverage: normalizedSkills.length,
    avgSkillWeight: 68
  }];

  const gapSkills = targetCareerSkills
    .filter(skill => !normalizedSkills.includes(skill.name))
    .map(skill => ({
      skill: skill.name,
      requiredWeight: skill.weight,
      hasSkill: false,
      gap: skill.weight
    }));

  const totalRequired = targetCareerSkills.reduce((sum, s) => sum + s.weight, 0) || 1;
  const totalGap = gapSkills.reduce((sum, s) => sum + s.gap, 0);
  const skillGapScore = Math.min(100, Math.round((totalGap / totalRequired) * 100));

  return {
    targetCareerSkills,
    cityHotSkills,
    majorAdaptationPath,
    cityHotQualities: targetCity ? [{ name: `${targetCity}就业活跃度`, weight: 60 }] : [],
    careerProgressionPaths: targetCareer ? [
      { career: `${targetCareer}（中级）`, weight: 70, reason: 'fallback-vertical' }
    ] : [],
    careerSwitchPaths: targetCareer ? [
      { career: '产品经理', weight: 65, reason: 'fallback-switch' },
      { career: '测试工程师', weight: 60, reason: 'fallback-switch' }
    ] : [],
    skillGapScore,
    skillGapLevel: scoreToLevel(100 - skillGapScore),
    gapSkills,
    usedFallback: true,
    fallbackReason: 'neo4j_unavailable',
    major,
    targetCity
  };
}

function buildEvidenceSummary(payload) {
  const { targetCareer, targetCity, major, education, weeklyHours, evidence } = payload;
  const topCareerSkills = (evidence.targetCareerSkills || []).slice(0, 4);
  const topCitySkills = (evidence.cityHotSkills || []).slice(0, 4);
  const gapSkills = (evidence.gapSkills || []).slice(0, 3);
  const majorPath = (evidence.majorAdaptationPath || []).slice(0, 3);

  const evidenceNarrative = [];
  if (topCareerSkills.length) {
    evidenceNarrative.push(`知识图谱在目标职业“${targetCareer}”上检索到核心技能：${topCareerSkills.map(s => `${s.name}(${s.weight})`).join('、')}`);
  }
  if (topCitySkills.length) {
    evidenceNarrative.push(`在目标城市“${targetCity}”相关岗位中，热门技能集中在：${topCitySkills.map(s => `${s.name}(热度${s.demandCount})`).join('、')}`);
  }
  if (majorPath.length) {
    evidenceNarrative.push(`专业“${major}”与岗位路径的关联结果显示：${majorPath.map(p => `${p.job}(覆盖${p.skillCoverage})`).join('、')}`);
  }

  const recommendationReason = [
    `你的目标职业是“${targetCareer}”，当前学历为${education}，计划每周投入${Number(weeklyHours || 10)}小时。`,
    evidenceNarrative[0] || `系统已基于知识图谱分析“${targetCareer}”的岗位能力结构。`,
    topCitySkills.length ? evidenceNarrative[1] : `系统已对目标城市“${targetCity}”的技能热度做对比分析。`
  ].join('');

  const gapInsight = gapSkills.length
    ? `当前最明显的能力缺口集中在：${gapSkills.map(s => s.skill).join('、')}。这些技能直接来自目标职业或目标城市岗位图谱关系。`
    : `你已覆盖当前检索到的大部分核心技能，后续应把重点放在项目实战和简历表达上。`;

  const majorInsight = majorPath.length
    ? `你的专业“${major}”在知识图谱中可映射到${majorPath[0].job}等岗位路径，说明存在明确转化路线，但仍需补齐岗位核心技能。`
    : `图谱中暂未检索到专业“${major}”的强关联岗位路径，建议通过项目经历建立新的能力证据。`;

  const evidenceCards = [
    ...topCareerSkills.map(skill => ({
      title: `目标职业技能：${skill.name}`,
      metric: `${skill.weight}`,
      relationPath: (skill.evidence || []).join(' / ') || 'Career-REQUIRES',
      detail: `该技能由目标职业“${targetCareer}”在知识图谱中的岗位能力关系直接命中。`
    })),
    ...topCitySkills.map(skill => ({
      title: `城市热度技能：${skill.name}`,
      metric: `热度${skill.demandCount}`,
      relationPath: 'City<-IN_CITY-Job-REQUIRES_SKILL-Skill',
      detail: `该技能在目标城市“${targetCity}”对应岗位中出现频次较高，代表区域市场更关注这项能力。`
    })),
    ...majorPath.map(path => ({
      title: `专业适配岗位：${path.job}`,
      metric: `覆盖${path.skillCoverage}`,
      relationPath: 'Major<-REQUIRES_MAJOR-Job',
      detail: `专业“${major}”与岗位“${path.job}”之间存在可追踪的图谱路径，平均技能权重为${path.avgSkillWeight}。`
    }))
  ].slice(0, 8);

  return {
    recommendationReason,
    gapInsight,
    majorInsight,
    evidenceNarrative,
    evidenceCards,
    graphStatus: evidence.usedFallback ? 'fallback' : 'live'
  };
}

function clampScore(n) {
  const v = Number(n);
  if (!Number.isFinite(v)) return 0;
  return Math.max(0, Math.min(100, Math.round(v)));
}

function normalizeTokenSet(list) {
  return new Set(
    (Array.isArray(list) ? list : [])
      .map((x) => String(x || "").trim().toLowerCase())
      .filter(Boolean)
  );
}

function estimateSoftPowerScore({ userSkills = [], resumeFacts = null }) {
  const softLexicon = [
    "沟通", "协作", "团队", "抗压", "学习能力", "创新", "表达", "执行", "责任心",
    "问题解决", "复盘", "协调", "自驱", "主动", "逻辑", "分析"
  ];
  const skillText = (userSkills || []).map((s) => String(s || "")).join(" ");
  const resumeText = [
    resumeFacts?.internshipSummary || "",
    resumeFacts?.projectSummary || ""
  ].join(" ");
  const union = `${skillText} ${resumeText}`;
  let hit = 0;
  for (const kw of softLexicon) {
    if (union.includes(kw)) hit++;
  }
  const base = Math.min(100, hit * 8 + (resumeFacts?.internshipSummary ? 12 : 0));
  return clampScore(base);
}

function parseWeightConfigFromEnv() {
  const fallback = {
    tech: { basicRequirement: 0.20, occupationalSkill: 0.45, professionalQuality: 0.20, developmentPotential: 0.15 },
    productOps: { basicRequirement: 0.25, occupationalSkill: 0.35, professionalQuality: 0.25, developmentPotential: 0.15 },
    general: { basicRequirement: 0.25, occupationalSkill: 0.40, professionalQuality: 0.20, developmentPotential: 0.15 }
  };
  const raw = process.env.EMPLOYMENT_DIMENSION_WEIGHTS;
  if (!raw) return fallback;
  try {
    const parsed = JSON.parse(raw);
    const normalize = (w, fb) => {
      if (!w || typeof w !== "object") return fb;
      const b = Number(w.basicRequirement ?? fb.basicRequirement);
      const o = Number(w.occupationalSkill ?? fb.occupationalSkill);
      const p = Number(w.professionalQuality ?? fb.professionalQuality);
      const d = Number(w.developmentPotential ?? fb.developmentPotential);
      const sum = b + o + p + d;
      if (!Number.isFinite(sum) || sum <= 0) return fb;
      return {
        basicRequirement: Number((b / sum).toFixed(4)),
        occupationalSkill: Number((o / sum).toFixed(4)),
        professionalQuality: Number((p / sum).toFixed(4)),
        developmentPotential: Number((d / sum).toFixed(4))
      };
    };
    return {
      tech: normalize(parsed.tech, fallback.tech),
      productOps: normalize(parsed.productOps, fallback.productOps),
      general: normalize(parsed.general, fallback.general)
    };
  } catch {
    return fallback;
  }
}

const EMPLOYMENT_WEIGHT_CONFIG = parseWeightConfigFromEnv();

function computeEmploymentAbilityScores(payload = {}) {
  const {
    targetCareer,
    targetCity,
    major,
    education,
    weeklyHours,
    userSkills = [],
    resumeFacts = null,
    evidence = {}
  } = payload;

  const skillSet = normalizeTokenSet(userSkills);
  const requiredSkills = Array.isArray(evidence.targetCareerSkills) ? evidence.targetCareerSkills : [];
  const cityHotSkills = Array.isArray(evidence.cityHotSkills) ? evidence.cityHotSkills : [];
  const requiredNames = requiredSkills.map((x) => String(x?.name || "").trim()).filter(Boolean);
  const matchedRequired = requiredNames.filter((name) => skillSet.has(name.toLowerCase()));
  const requiredCoverage = requiredNames.length
    ? (matchedRequired.length / requiredNames.length) * 100
    : 0;

  const cityNames = cityHotSkills.map((x) => String(x?.name || "").trim()).filter(Boolean);
  const matchedCityHot = cityNames.filter((name) => skillSet.has(name.toLowerCase()));
  const cityAlignment = cityNames.length
    ? (matchedCityHot.length / cityNames.length) * 100
    : 0;

  const certCount = (resumeFacts?.certificates || []).filter(Boolean).length;
  const internshipSummaryLen = String(resumeFacts?.internshipSummary || "").trim().length;
  const projectSummaryLen = String(resumeFacts?.projectSummary || "").trim().length;
  const resumeTextLength = Number(resumeFacts?.resumeTextLength || 0);
  const hardSkillCount = userSkills.filter(Boolean).length;
  const internships = Array.isArray(resumeFacts?.internships) ? resumeFacts.internships : [];
  const projects = Array.isArray(resumeFacts?.projects) ? resumeFacts.projects : [];
  const softSkillEvidenceList = Array.isArray(resumeFacts?.softSkillEvidence) ? resumeFacts.softSkillEvidence : [];
  const allTaskItems = [
    ...internships.flatMap((x) => (Array.isArray(x?.tasks) ? x.tasks : [])),
    ...projects.flatMap((x) => (Array.isArray(x?.tasks) ? x.tasks : []))
  ].filter(Boolean);
  const taskComplexitySignals = allTaskItems.filter((t) => String(t?.complexity || "").trim()).length;
  const taskOutcomeSignals = allTaskItems.filter((t) => String(t?.outcome || "").trim()).length;
  const taskWithSkillSignals = allTaskItems.filter((t) => Array.isArray(t?.usedSkills) && t.usedSkills.length > 0).length;

  const basicsFilled = [
    targetCareer,
    targetCity,
    major,
    education,
    Number(weeklyHours || 0) > 0 ? "weeklyHours" : ""
  ].filter((x) => String(x || "").trim()).length;
  const basicsScore = (basicsFilled / 5) * 100;
  const hardSkillScore = Math.min(100, hardSkillCount * 10);
  const certScore = Math.min(100, certCount * 20);
  const internshipScore = internshipSummaryLen >= 20 ? 100 : internshipSummaryLen >= 8 ? 70 : 20;
  const projectScore = projectSummaryLen >= 20 ? 100 : projectSummaryLen >= 8 ? 70 : 20;
  const learningCommitmentScore = Math.min(100, (Number(weeklyHours || 0) / 20) * 100);
  const softEvidenceMap = (() => {
    const map = new Map();
    for (const item of softSkillEvidenceList) {
      const key = String(item?.skill || "").trim();
      if (!key) continue;
      const arr = map.get(key) || [];
      arr.push(item);
      map.set(key, arr);
    }
    return map;
  })();
  const softPowerScoreBase = estimateSoftPowerScore({ userSkills, resumeFacts });
  const softPowerScore = clampScore(
    softPowerScoreBase * 0.45 +
      Math.min(100, softSkillEvidenceList.length * 20) * 0.55
  );
  const skillMatchScore = 100 - clampScore(evidence.skillGapScore || 0);
  const innovationLexicon = ["创新", "优化", "改进", "专利", "竞赛", "创意", "重构", "提效"];
  const commLexicon = ["沟通", "协作", "汇报", "表达", "跨部门", "协调"];
  const pressureLexicon = ["抗压", "高并发", "故障", "应急", "排障", "deadline", "加班"];
  const internLexicon = ["实习", "项目", "课程设计", "开源", "社团", "竞赛"];
  const unionText = [
    ...(userSkills || []),
    resumeFacts?.internshipSummary || "",
    resumeFacts?.projectSummary || ""
  ]
    .join(" ")
    .toLowerCase();
  const hitCount = (lexicon) =>
    lexicon.reduce((acc, kw) => (unionText.includes(String(kw).toLowerCase()) ? acc + 1 : acc), 0);
  const innovationHitCount = hitCount(innovationLexicon) + (softEvidenceMap.get("创新") || []).length + (softEvidenceMap.get("学习力") || []).length;
  const communicationHitCount = hitCount(commLexicon) + (softEvidenceMap.get("沟通") || []).length + (softEvidenceMap.get("协作") || []).length;
  const pressureHitCount = hitCount(pressureLexicon) + (softEvidenceMap.get("抗压") || []).length;
  const internshipHitCount = hitCount(internLexicon);

  const innovationScore = clampScore(innovationHitCount * 14 + (projectSummaryLen >= 20 ? 12 : 0) + taskComplexitySignals * 6);
  const communicationScore = clampScore(communicationHitCount * 14 + Math.min(100, softSkillEvidenceList.length * 10) * 0.3 + 20);
  const pressureScore = clampScore(pressureHitCount * 14 + taskComplexitySignals * 6 + 18);
  const internshipAbilityScore = clampScore(
    internshipHitCount * 8 +
      taskComplexitySignals * 7 +
      taskOutcomeSignals * 7 +
      taskWithSkillSignals * 5 +
      (internshipSummaryLen >= 20 ? 15 : 0)
  );
  const verticalChains = Array.isArray(evidence.careerProgressionPaths) ? evidence.careerProgressionPaths : [];
  const switchChains = Array.isArray(evidence.careerSwitchPaths) ? evidence.careerSwitchPaths : [];
  const multiHopPathCount = verticalChains.length + switchChains.length;
  const avgHop = (() => {
    const hops = [...verticalChains, ...switchChains].map((x) => Number(x?.hopCount || 0)).filter((n) => Number.isFinite(n) && n > 0);
    if (!hops.length) return 0;
    return hops.reduce((a, b) => a + b, 0) / hops.length;
  })();
  const pathEvidenceScore = clampScore(
    Math.min(
      100,
      (evidence.majorAdaptationPath || []).length * 16 +
        (evidence.cityHotSkills || []).length * 6 +
        multiHopPathCount * 6 +
        avgHop * 8
    )
  );

  const educationRank = (edu) => {
    const s = String(edu || "");
    if (/博士/.test(s)) return 100;
    if (/硕士|研究生/.test(s)) return 88;
    if (/本科/.test(s)) return 75;
    if (/大专/.test(s)) return 60;
    return 50;
  };
  const educationScore = educationRank(education);

  // 四维模型：基础要求 / 职业技能 / 职业素养 / 发展潜力
  const basicRequirementScore = clampScore(
    basicsScore * 0.45 + educationScore * 0.25 + internshipAbilityScore * 0.15 + learningCommitmentScore * 0.15
  );
  const occupationalSkillScore = clampScore(
    skillMatchScore * 0.40 + requiredCoverage * 0.30 + certScore * 0.15 + cityAlignment * 0.15
  );
  const professionalQualityScore = clampScore(
    softPowerScore * 0.35 + communicationScore * 0.30 + pressureScore * 0.20 + innovationScore * 0.15
  );
  const developmentPotentialScore = clampScore(
    learningCommitmentScore * 0.35 + projectScore * 0.25 + innovationScore * 0.20 + pathEvidenceScore * 0.20
  );

  const careerText = String(targetCareer || "").toLowerCase();
  const isTechCareer = /开发|算法|ai|数据|测试|运维|工程师|java|前端|后端/.test(careerText);
  const isProductOpsCareer = /产品|运营|市场|商务|项目|顾问/.test(careerText);
  const weightProfile = isTechCareer ? "tech" : isProductOpsCareer ? "productOps" : "general";
  const dimensionWeights = EMPLOYMENT_WEIGHT_CONFIG[weightProfile] || EMPLOYMENT_WEIGHT_CONFIG.general;

  const multiDimensionalMatchScore = clampScore(
    basicRequirementScore * dimensionWeights.basicRequirement +
      occupationalSkillScore * dimensionWeights.occupationalSkill +
      professionalQualityScore * dimensionWeights.professionalQuality +
      developmentPotentialScore * dimensionWeights.developmentPotential
  );

  // 准确性指标：用于对齐题目指标要求
  const keySkillMatchAccuracy = clampScore(
    occupationalSkillScore * 0.65 + requiredCoverage * 0.20 + skillMatchScore * 0.15
  );
  const portraitKeyInfoAccuracy = clampScore(
    basicsScore * 0.35 +
      clampScore(Math.min(100, resumeTextLength / 20)) * 0.25 +
      clampScore((hardSkillCount >= 3 ? 100 : hardSkillCount * 25)) * 0.20 +
      clampScore((certCount > 0 ? 100 : 60)) * 0.20
  );
  const qualityTargets = {
    skillMatchAccuracyTarget: 80,
    portraitKeyInfoAccuracyTarget: 90
  };
  const qualityFlags = {
    skillMatchAccuracyPass: keySkillMatchAccuracy >= qualityTargets.skillMatchAccuracyTarget,
    portraitKeyInfoAccuracyPass: portraitKeyInfoAccuracy >= qualityTargets.portraitKeyInfoAccuracyTarget
  };

  const completenessScore = clampScore(
    basicsScore * 0.30 +
      hardSkillScore * 0.25 +
      certScore * 0.15 +
      internshipScore * 0.15 +
      projectScore * 0.10 +
      learningCommitmentScore * 0.05
  );

  const competitivenessScore = clampScore(
    multiDimensionalMatchScore * 0.70 +
      occupationalSkillScore * 0.15 +
      professionalQualityScore * 0.10 +
      developmentPotentialScore * 0.05
  );

  const graphEvidenceHitCount =
    (Array.isArray(requiredNames) ? requiredNames.length : 0) +
    (Array.isArray(cityNames) ? cityNames.length : 0) +
    (Array.isArray(evidence.majorAdaptationPath) ? evidence.majorAdaptationPath.length : 0) +
    (Array.isArray(evidence.gapSkills) ? evidence.gapSkills.length : 0) +
    multiHopPathCount;
  const graphEvidenceConfidence = clampScore(
    Math.min(100, graphEvidenceHitCount * 6 + matchedRequired.length * 8 + matchedCityHot.length * 4)
  );
  const resumeInfoScore = clampScore(
    Math.min(100, resumeTextLength / 18) * 0.55 +
      clampScore((internshipSummaryLen >= 20 ? 100 : internshipSummaryLen * 3)) * 0.25 +
      clampScore((projectSummaryLen >= 20 ? 100 : projectSummaryLen * 3)) * 0.20
  );
  const confidenceScore = clampScore(
    completenessScore * 0.40 + graphEvidenceConfidence * 0.35 + resumeInfoScore * 0.25
  );

  const levelByScore = (s) => (s >= 85 ? "优秀" : s >= 70 ? "良好" : s >= 55 ? "中等" : "待提升");
  const shortfall = (evidence.gapSkills || []).slice(0, 3).map((g) => g.skill).filter(Boolean);

  return {
    completenessScore,
    competitivenessScore,
    confidenceScore,
    levels: {
      completeness: levelByScore(completenessScore),
      competitiveness: levelByScore(competitivenessScore),
      confidence: levelByScore(confidenceScore)
    },
    subScores: {
      basicsScore: clampScore(basicsScore),
      hardSkillScore: clampScore(hardSkillScore),
      certificateScore: clampScore(certScore),
      internshipScore: clampScore(internshipScore),
      projectScore: clampScore(projectScore),
      learningCommitmentScore: clampScore(learningCommitmentScore),
      innovationScore: clampScore(innovationScore),
      communicationScore: clampScore(communicationScore),
      pressureScore: clampScore(pressureScore),
      internshipAbilityScore: clampScore(internshipAbilityScore),
      innovationHitCount,
      communicationHitCount,
      pressureHitCount,
      internshipHitCount,
      taskComplexitySignals,
      taskOutcomeSignals,
      taskWithSkillSignals,
      softSkillEvidenceCount: softSkillEvidenceList.length,
      internshipSummaryLen,
      projectSummaryLen,
      weeklyHours: Number(weeklyHours || 0),
      skillMatchScore: clampScore(skillMatchScore),
      requiredCoverage: clampScore(requiredCoverage),
      cityAlignment: clampScore(cityAlignment),
      softPowerScore: clampScore(softPowerScore)
    },
    dimensionScores: {
      basicRequirementScore,
      occupationalSkillScore,
      professionalQualityScore,
      developmentPotentialScore,
      weightedOverallScore: multiDimensionalMatchScore
    },
    dimensionWeights,
    weightProfile,
    accuracyMetrics: {
      keySkillMatchAccuracy,
      portraitKeyInfoAccuracy
    },
    qualityTargets,
    qualityFlags,
    evidenceSummary: {
      matchedRequiredSkills: matchedRequired.slice(0, 8),
      requiredSkillCount: requiredNames.length,
      cityHotHitSkills: matchedCityHot.slice(0, 8),
      cityHotSkillCount: cityNames.length,
      certificateCount: certCount,
      hardSkillCount,
      primaryGaps: shortfall,
      resumeTextLength,
      graphEvidenceHitCount,
      multiHopPathCount,
      avgHop: Number(avgHop.toFixed(2))
    },
    explainabilityReport: {
      scoringFormulaSnippet: {
        completeness: "0.30*基础信息 + 0.25*专业技能 + 0.15*证书 + 0.15*实习 + 0.10*项目 + 0.05*学习投入",
        competitiveness: "0.70*四维加权总分 + 0.15*职业技能维 + 0.10*职业素养维 + 0.05*发展潜力维",
        confidence: "0.40*完整度 + 0.35*图谱命中强度 + 0.25*简历信息量"
      },
      keyEvidenceItems: [
        `核心技能命中 ${matchedRequired.length}/${requiredNames.length}`,
        `城市热门技能命中 ${matchedCityHot.length}/${cityNames.length}`,
        `图谱关系命中条目 ${graphEvidenceHitCount} 条`,
        `简历信息量 ${resumeTextLength} 字`,
        `实习摘要 ${internshipSummaryLen} 字，项目摘要 ${projectSummaryLen} 字`
      ],
      dimensionWeighting: {
        profile: weightProfile,
        weights: dimensionWeights
      }
    },
    explanation: {
      completeness:
        `完整度反映画像材料是否齐全：基础信息填充、硬技能条目、证书与实习/项目证据越充分，得分越高。当前基础信息完整度 ${clampScore(
          basicsScore
        )}，证书条目 ${certCount}，实习文本长度 ${internshipSummaryLen}。`,
      competitiveness:
        `竞争力反映你与目标岗位的即战力契合：技能匹配分 ${clampScore(skillMatchScore)}，核心技能覆盖 ${clampScore(
          requiredCoverage
        )}，城市热门技能对齐 ${clampScore(cityAlignment)}，软实力信号 ${clampScore(softPowerScore)}。`,
      multiDimensional:
        `四维匹配模型（基础要求/职业技能/职业素养/发展潜力）综合得分 ${multiDimensionalMatchScore}。` +
        `当前准确性指标：关键技能匹配准确率 ${keySkillMatchAccuracy}（目标≥80），画像关键信息准确率 ${portraitKeyInfoAccuracy}（目标≥90）。`,
      confidence:
        `评分置信度 ${confidenceScore}：由完整度 ${completenessScore}、图谱命中强度 ${graphEvidenceConfidence}、简历信息量得分 ${resumeInfoScore} 综合计算。`
    }
  };
}

const JD_SAMPLE_FILE = path.join(__dirname, "a13基于AI的大学生职业规划智能体-JD采样数据 (1).csv");
const JD_SKILL_KEYWORDS = [
  "java", "spring", "vue", "react", "mysql", "python", "sql", "linux", "docker", "k8s",
  "测试", "自动化", "数据分析", "机器学习", "沟通", "协作", "抗压", "创新", "项目管理", "产品"
];
let jdTrendCache = { mtimeMs: 0, rows: null };

function normalizeText(input) {
  return String(input || "").toLowerCase().trim();
}

function tokenizeCareerName(name) {
  return normalizeText(name)
    .replace(/（.*?）|\(.*?\)|【.*?】|\[.*?\]/g, " ")
    .replace(/工程师|专员|顾问|助理|经理|主管|总监|岗位|方向/g, " ")
    .split(/[\s/、,，\-]+/)
    .map((s) => s.trim())
    .filter((s) => s.length >= 2);
}

function cityCoreName(city) {
  const raw = normalizeText(city);
  if (!raw) return "";
  // 兼容前端占位符，避免把 “—/未知/全国” 当作真实城市过滤掉全部样本
  if (raw === "—" || raw === "-" || raw.includes("未知") || raw === "全国" || raw === "不限") return "";
  return raw.replace(/[省市州县区旗]/g, "");
}

function safeRatio(numerator, denominator) {
  if (!denominator) return 0;
  return Math.round((numerator / denominator) * 100);
}

function countKeywordHits(text, keywords) {
  const s = normalizeText(text);
  let hit = 0;
  for (const kw of keywords) {
    if (s.includes(normalizeText(kw))) hit++;
  }
  return hit;
}

function loadJdRowsCached() {
  const fs = require("fs");
  if (!fs.existsSync(JD_SAMPLE_FILE)) return [];
  const stat = fs.statSync(JD_SAMPLE_FILE);
  if (jdTrendCache.rows && jdTrendCache.mtimeMs === stat.mtimeMs) {
    return jdTrendCache.rows;
  }
  const wb = XLSX.readFile(JD_SAMPLE_FILE, { raw: false, codepage: 65001 });
  const ws = wb.Sheets[wb.SheetNames[0]];
  const rows = XLSX.utils.sheet_to_json(ws, { header: 1, defval: "" });
  jdTrendCache = { mtimeMs: stat.mtimeMs, rows };
  return rows;
}

function buildIndustryTrendSnapshot({ targetCareer, targetCity, topN = 5 }) {
  const rows = loadJdRowsCached();
  if (!rows.length) {
    return {
      source: { type: "jd_csv", file: path.basename(JD_SAMPLE_FILE), available: false },
      summary: "未检测到可用 JD 采样数据，无法生成趋势快照。",
      sampleSize: 0,
      matchedSampleSize: 0,
      topSkills: [],
      topIndustries: []
    };
  }

  const dataRows = rows.slice(1).filter((r) => Array.isArray(r) && r.length >= 9);
  const tokens = tokenizeCareerName(targetCareer);
  const cityName = cityCoreName(targetCity);
  const matchBy = ({ useCareer = true, useCity = true }) =>
    dataRows.filter((r) => {
      const title = normalizeText(r[0]);
      const city = normalizeText(r[1]);
      const desc = normalizeText(r[8]);
      const hitCareer = !useCareer
        ? true
        : tokens.length
        ? tokens.some((t) => title.includes(t) || desc.includes(t))
        : true;
      const hitCity = !useCity ? true : cityName ? city.includes(cityName) : true;
      return hitCareer && hitCity;
    });

  let matched = matchBy({ useCareer: true, useCity: true });
  let fallbackMode = "career+city";
  // 回退1：忽略城市过滤（目标城市为空/占位符时常导致 0 命中）
  if (!matched.length) {
    matched = matchBy({ useCareer: true, useCity: false });
    fallbackMode = "career_only";
  }
  // 回退2：再退到全量样本（保证趋势可从 CSV 挖出，避免“0条样本”）
  if (!matched.length) {
    matched = dataRows.slice(0, Math.min(800, dataRows.length));
    fallbackMode = "global_fallback";
  }

  const skillCounter = new Map();
  const industryCounter = new Map();
  for (const row of matched) {
    const industry = String(row[4] || "").trim();
    if (industry) {
      const firstIndustry = industry.split(/[;,，、]/)[0].trim();
      if (firstIndustry) {
        industryCounter.set(firstIndustry, (industryCounter.get(firstIndustry) || 0) + 1);
      }
    }
    const titleDesc = `${row[0] || ""} ${row[8] || ""}`;
    for (const kw of JD_SKILL_KEYWORDS) {
      if (normalizeText(titleDesc).includes(normalizeText(kw))) {
        skillCounter.set(kw, (skillCounter.get(kw) || 0) + 1);
      }
    }
  }

  const toTopList = (counter) =>
    [...counter.entries()]
      .sort((a, b) => b[1] - a[1])
      .slice(0, Math.max(1, topN))
      .map(([name, count]) => ({ name, count, ratio: safeRatio(count, matched.length || 1) }));

  const topSkills = toTopList(skillCounter);
  const topIndustries = toTopList(industryCounter);
  const latest = matched.length ? String(matched[0][9] || "").trim() : "";
  return {
    source: {
      type: "jd_csv",
      file: path.basename(JD_SAMPLE_FILE),
      available: true,
      generatedAt: new Date().toISOString(),
      latestPublishedAt: latest || null
    },
    summary: `基于${matched.length}条岗位样本生成趋势快照（匹配模式：${fallbackMode}），重点反映目标岗位与城市的技能热度和行业分布。`,
    sampleSize: dataRows.length,
    matchedSampleSize: matched.length,
    topSkills,
    topIndustries,
    citation: `数据来源：${path.basename(JD_SAMPLE_FILE)}（本地岗位样本）`
  };
}

function gapSkillsLabel(evidence, topN = 3) {
  return (evidence?.gapSkills || []).slice(0, topN).map(s => s.skill).join('、');
}

async function persistUserGraphToNeo4j(payload) {
  const {
    userId,
    targetCareer,
    targetCity,
    major,
    userSkills = [],
    evidence = {},
    quickCareerType,
    resumeFacts = null
  } = payload;

  let session = null;
  try {
    session = neo4jDriver.session({ defaultAccessMode: neo4j.session.WRITE });

    await session.run(
      `MERGE (u:User {id: $userId})
       SET u.name = coalesce(u.name, $userName),
           u.quickCareerType = $quickCareerType,
           u.updatedAt = datetime()` ,
      {
        userId: String(userId),
        userName: `用户${userId}`,
        quickCareerType: quickCareerType || null
      }
    );

    // 关键修复：用户重新编辑初步画像时，先清理旧关系，避免关系不断追加
    await session.run(
      `MATCH (u:User {id: $userId})-[r:TARGETS|TARGET_JOB|LOCATED_IN|MAJORED_IN|HAS_SKILL|LACKS_SKILL]->()
       DELETE r`,
      { userId: String(userId) }
    );
    await session.run(
      `MATCH (u:User {id: $userId})-[r:SHOWS_SOFT_SKILL|HAS_INTERNSHIP|HAS_PROJECT|DID_TASK|USED_SKILL|ACHIEVED_RESULT]->()
       DELETE r`,
      { userId: String(userId) }
    );

    const targetJobName = String(evidence?.targetJob || targetCareer || '').trim()
    const linkedCareerName = String(evidence?.linkedCareer || targetCareer || targetJobName || '').trim()
    const cityForGraph = String(
      evidence?.graphMatchHints?.resolvedCityName || targetCity || ''
    ).trim()
    const majorForGraph = String(
      evidence?.graphMatchHints?.resolvedMajorName || major || ''
    ).trim()

    if (targetJobName) {
      await session.run(
        `MERGE (u:User {id: $userId})
         MERGE (j:Job {name: $targetJob})
         MERGE (u)-[:TARGET_JOB]->(j)`,
        { userId: String(userId), targetJob: targetJobName }
      )
    }

    if (linkedCareerName) {
      await session.run(
        `MERGE (u:User {id: $userId})
         MERGE (c:Career {name: $targetCareer})
         MERGE (u)-[:TARGETS]->(c)`,
        { userId: String(userId), targetCareer: linkedCareerName }
      )

      if (targetJobName) {
        await session.run(
          `MERGE (c:Career {name: $career})
           MERGE (j:Job {name: $job})
           MERGE (c)-[:ALIGNS_WITH]->(j)`,
          { career: linkedCareerName, job: targetJobName }
        )
      }
    }

    if (cityForGraph) {
      await session.run(
        `MERGE (u:User {id: $userId})
         MERGE (c:City {name: $targetCity})
         MERGE (u)-[:LOCATED_IN]->(c)`,
        { userId: String(userId), targetCity: cityForGraph }
      );
    }

    if (majorForGraph) {
      await session.run(
        `MERGE (u:User {id: $userId})
         MERGE (m:Major {name: $major})
         MERGE (u)-[:MAJORED_IN]->(m)`,
        { userId: String(userId), major: majorForGraph }
      );
    }

    for (const skill of userSkills) {
      if (!skill) continue;
      await session.run(
        `MERGE (u:User {id: $userId})
         MERGE (s:Skill {name: $skill})
         MERGE (u)-[:HAS_SKILL]->(s)`,
        { userId: String(userId), skill: String(skill).trim() }
      );
    }

    for (const item of (evidence.gapSkills || []).slice(0, 8)) {
      if (!item?.skill) continue;
      await session.run(
        `MERGE (u:User {id: $userId})
         MERGE (s:Skill {name: $skill})
         MERGE (u)-[r:LACKS_SKILL]->(s)
         SET r.weight = $weight`,
        {
          userId: String(userId),
          skill: String(item.skill).trim(),
          weight: Number(item.requiredWeight || item.gap || 0)
        }
      );
    }

    const softSkillEvidence = Array.isArray(resumeFacts?.softSkillEvidence) ? resumeFacts.softSkillEvidence : [];
    for (const s of softSkillEvidence.slice(0, 20)) {
      const skill = String(s?.skill || "").trim();
      const evidenceText = String(s?.evidence || "").trim();
      if (!skill || !evidenceText) continue;
      await session.run(
        `MERGE (u:User {id: $userId})
         MERGE (ss:SoftSkill {name: $skill})
         MERGE (u)-[r:SHOWS_SOFT_SKILL]->(ss)
         SET r.evidence = $evidence,
             r.confidence = $confidence,
             r.source = $source,
             r.updatedAt = datetime()`,
        {
          userId: String(userId),
          skill,
          evidence: evidenceText.slice(0, 500),
          confidence: Number(s?.confidence ?? 0.5),
          source: String(s?.source || "resume_llm_extract")
        }
      );
    }

    const internships = Array.isArray(resumeFacts?.internships) ? resumeFacts.internships : [];
    for (const x of internships.slice(0, 10)) {
      const internshipKey = `${String(userId)}::${String(x?.company || "")}::${String(x?.role || "")}::${String(x?.period || "")}`;
      await session.run(
        `MERGE (u:User {id: $userId})
         MERGE (i:Internship {key: $key})
         SET i.company = $company,
             i.role = $role,
             i.period = $period,
             i.summary = $summary,
             i.updatedAt = datetime()
         MERGE (u)-[:HAS_INTERNSHIP]->(i)`,
        {
          userId: String(userId),
          key: internshipKey,
          company: String(x?.company || "").slice(0, 120),
          role: String(x?.role || "").slice(0, 120),
          period: String(x?.period || "").slice(0, 80),
          summary: String(x?.summary || "").slice(0, 500)
        }
      );

      for (const t of (Array.isArray(x?.tasks) ? x.tasks : []).slice(0, 10)) {
        const taskKey = `${internshipKey}::${String(t?.task || "")}`.slice(0, 240);
        await session.run(
          `MATCH (i:Internship {key: $internshipKey})
           MERGE (tk:Task {key: $taskKey})
           SET tk.name = $task,
               tk.complexity = $complexity,
               tk.updatedAt = datetime()
           MERGE (i)-[:DID_TASK]->(tk)`,
          {
            internshipKey,
            taskKey,
            task: String(t?.task || "").slice(0, 180),
            complexity: String(t?.complexity || "").slice(0, 300)
          }
        );
        if (String(t?.outcome || "").trim()) {
          const outcomeKey = `${taskKey}::${String(t?.outcome || "")}`.slice(0, 240);
          await session.run(
            `MATCH (tk:Task {key: $taskKey})
             MERGE (o:Outcome {key: $outcomeKey})
             SET o.summary = $outcome,
                 o.updatedAt = datetime()
             MERGE (tk)-[:ACHIEVED_RESULT]->(o)`,
            { taskKey, outcomeKey, outcome: String(t?.outcome || "").slice(0, 500) }
          );
        }
        for (const us of parseSkillTokens(t?.usedSkills || []).slice(0, 8)) {
          await session.run(
            `MATCH (tk:Task {key: $taskKey})
             MERGE (s:Skill {name: $skill})
             MERGE (tk)-[:USED_SKILL]->(s)`,
            { taskKey, skill: String(us).slice(0, 80) }
          );
        }
      }
    }

    const projects = Array.isArray(resumeFacts?.projects) ? resumeFacts.projects : [];
    for (const x of projects.slice(0, 10)) {
      const projectKey = `${String(userId)}::${String(x?.name || "")}::${String(x?.role || "")}`.slice(0, 240);
      await session.run(
        `MERGE (u:User {id: $userId})
         MERGE (p:Project {key: $key})
         SET p.name = $name,
             p.role = $role,
             p.summary = $summary,
             p.updatedAt = datetime()
         MERGE (u)-[:HAS_PROJECT]->(p)`,
        {
          userId: String(userId),
          key: projectKey,
          name: String(x?.name || "").slice(0, 120),
          role: String(x?.role || "").slice(0, 120),
          summary: String(x?.summary || "").slice(0, 500)
        }
      );
      for (const t of (Array.isArray(x?.tasks) ? x.tasks : []).slice(0, 10)) {
        const taskKey = `${projectKey}::${String(t?.task || "")}`.slice(0, 240);
        await session.run(
          `MATCH (p:Project {key: $projectKey})
           MERGE (tk:Task {key: $taskKey})
           SET tk.name = $task,
               tk.complexity = $complexity,
               tk.updatedAt = datetime()
           MERGE (p)-[:DID_TASK]->(tk)`,
          {
            projectKey,
            taskKey,
            task: String(t?.task || "").slice(0, 180),
            complexity: String(t?.complexity || "").slice(0, 300)
          }
        );
        if (String(t?.outcome || "").trim()) {
          const outcomeKey = `${taskKey}::${String(t?.outcome || "")}`.slice(0, 240);
          await session.run(
            `MATCH (tk:Task {key: $taskKey})
             MERGE (o:Outcome {key: $outcomeKey})
             SET o.summary = $outcome,
                 o.updatedAt = datetime()
             MERGE (tk)-[:ACHIEVED_RESULT]->(o)`,
            { taskKey, outcomeKey, outcome: String(t?.outcome || "").slice(0, 500) }
          );
        }
        for (const us of parseSkillTokens(t?.usedSkills || []).slice(0, 8)) {
          await session.run(
            `MATCH (tk:Task {key: $taskKey})
             MERGE (s:Skill {name: $skill})
             MERGE (tk)-[:USED_SKILL]->(s)`,
            { taskKey, skill: String(us).slice(0, 80) }
          );
        }
      }
    }

    const snapshotRes = await session.run(
      `MATCH (u:User {id: $userId})
       OPTIONAL MATCH (u)-[:TARGETS]->(c:Career)
       OPTIONAL MATCH (u)-[:TARGET_JOB]->(j:Job)
       OPTIONAL MATCH (u)-[:LOCATED_IN]->(city:City)
       OPTIONAL MATCH (u)-[:MAJORED_IN]->(m:Major)
       OPTIONAL MATCH (u)-[:HAS_SKILL]->(hs:Skill)
       OPTIONAL MATCH (u)-[:LACKS_SKILL]->(ls:Skill)
       OPTIONAL MATCH (u)-[:SHOWS_SOFT_SKILL]->(ss:SoftSkill)
       OPTIONAL MATCH (u)-[:HAS_INTERNSHIP]->(intern:Internship)
       OPTIONAL MATCH (u)-[:HAS_PROJECT]->(proj:Project)
       RETURN u.id AS userId,
              collect(DISTINCT c.name) AS careers,
              collect(DISTINCT j.name) AS jobs,
              collect(DISTINCT city.name) AS cities,
              collect(DISTINCT m.name) AS majors,
              collect(DISTINCT hs.name) AS hasSkills,
              collect(DISTINCT ls.name) AS lacksSkills,
              collect(DISTINCT ss.name) AS softSkills,
              count(DISTINCT intern) AS internshipCount,
              count(DISTINCT proj) AS projectCount`,
      { userId: String(userId) }
    );

    const row = snapshotRes.records[0];
    return row ? {
      userId: row.get('userId'),
      careers: row.get('careers').filter(Boolean),
      jobs: row.get('jobs').filter(Boolean),
      cities: row.get('cities').filter(Boolean),
      majors: row.get('majors').filter(Boolean),
      hasSkills: row.get('hasSkills').filter(Boolean),
      lacksSkills: row.get('lacksSkills').filter(Boolean),
      softSkills: row.get('softSkills').filter(Boolean),
      internshipCount: Number(row.get('internshipCount')?.toNumber?.() ?? row.get('internshipCount') ?? 0),
      projectCount: Number(row.get('projectCount')?.toNumber?.() ?? row.get('projectCount') ?? 0)
    } : null;
  } catch (error) {
    console.warn('[GraphRAG] persist user graph failed:', error.message);
    return null;
  } finally {
    if (session) await session.close();
  }
}

/** 解析 AI 面试报告文本为结构化字段（供 Neo4j 回写） */
function parseInterviewReportPayload(rawReport) {
  let obj = null;
  if (typeof rawReport === "string") {
    const m = rawReport.match(/\{[\s\S]*\}/);
    if (m) {
      try {
        obj = JSON.parse(m[0]);
      } catch (_) {
        obj = null;
      }
    }
  } else if (rawReport && typeof rawReport === "object") {
    obj = rawReport;
  }
  if (!obj) return null;
  const totalScore = Number(obj.totalScore);
  const conclusion = String(
    obj.overallFeedback ||
      obj.professionalAssessment ||
      obj.encouragement ||
      obj.conclusion ||
      obj.gapAnalysis ||
      ""
  ).slice(0, 2000);
  const pickArr = (a) => (Array.isArray(a) ? a : []);
  const suggestion = (
    pickArr(obj.suggestions).join("；") ||
    pickArr(obj.learningSuggestions).join("；") ||
    pickArr(obj.detailedSuggestions).join("；") ||
    pickArr(obj.quantifiedSuggestions).join("；") ||
    String(obj.suggestion || obj.nextSteps || "")
  ).slice(0, 2000);
  const aiAnalysis = JSON.stringify(obj).slice(0, 4000);
  return {
    totalScore: Number.isFinite(totalScore) ? totalScore : 0,
    conclusion,
    suggestion,
    aiAnalysis,
  };
}

/** Neo4j：面试结果挂到 User 子图（HTTP 与 generate-report 共用） */
async function persistInterviewFeedbackToNeo4j(params) {
  const {
    userId,
    interviewId,
    totalScore = 0,
    conclusion = "",
    suggestion = "",
    aiAnalysis = "",
    interviewType = "",
    source = "simulation",
  } = params || {};
  const uid = String(userId || "").trim();
  if (!uid) return { saved: false, reason: "no_userId" };
  const iid = interviewId != null ? String(interviewId) : `iv_${Date.now()}`;
  let session = null;
  try {
    session = neo4jDriver.session({ defaultAccessMode: neo4j.session.WRITE });
    await session.run(
      `MERGE (u:User {id: $userId})
       SET u.lastInterviewAt = datetime(),
           u.lastInterviewScore = $totalScore,
           u.lastInterviewType = $interviewType
       MERGE (ir:InterviewRound {interviewId: $interviewId})
       SET ir.totalScore = $totalScore,
           ir.conclusion = $conclusion,
           ir.suggestion = $suggestion,
           ir.aiAnalysis = $aiAnalysis,
           ir.interviewType = $interviewType,
           ir.source = $source,
           ir.updatedAt = datetime()
       MERGE (u)-[r:COMPLETED_INTERVIEW]->(ir)
       SET r.at = datetime()`,
      {
        userId: uid,
        interviewId: iid,
        totalScore: Number(totalScore) || 0,
        conclusion: String(conclusion || "").slice(0, 2000),
        suggestion: String(suggestion || "").slice(0, 2000),
        aiAnalysis: String(aiAnalysis || "").slice(0, 4000),
        interviewType: String(interviewType || "").slice(0, 64),
        source: String(source || "simulation").slice(0, 64),
      }
    );
    return { saved: true, userId: uid, interviewId: iid };
  } finally {
    if (session) await session.close();
  }
}

async function persistInitialPortraitToSpringBoot(payload) {
  const {
    userId,
    quickCareerType,
    targetCareer,
    targetCity,
    major,
    education,
    weeklyHours,
    userSkills,
    evidence,
    userGraphSnapshot = null,
    abilityScores = null
  } = payload;

  const personalityTrait = JSON.stringify({
    quickCareerType,
    targetCareer,
    targetCity,
    major,
    education,
    weeklyHours,
    userSkills
  });

  const summary = buildEvidenceSummary({
    targetCareer,
    targetCity,
    major,
    education,
    weeklyHours,
    evidence
  });

  const developmentSuggestion = JSON.stringify({
    recommendationReason: summary.recommendationReason,
    gapInsight: summary.gapInsight,
    majorInsight: summary.majorInsight,
    evidenceNarrative: summary.evidenceNarrative,
    riskItems: [
      gapSkillsLabel(evidence, 3)
        ? `知识图谱显示当前最需要优先补齐的技能是：${gapSkillsLabel(evidence, 3)}`
        : '图谱未发现明显技能短板，建议把重心转向项目实战与面试表达。',
      evidence.cityHotSkills.length
        ? `目标城市“${targetCity}”的岗位热度主要集中在：${evidence.cityHotSkills.slice(0, 3).map(s => s.name).join('、')}`
        : `目标城市“${targetCity}”的岗位热度证据较少，建议补充同城岗位样本。`
    ],
    actionPlan3Months: [
      `第1月：优先补齐${gapSkillsLabel(evidence, 2) || '核心技能'}，按每周${weeklyHours || 10}小时推进`,
      `第2月：围绕${targetCareer}完成一个可展示项目，并对齐${(evidence.cityHotSkills || []).slice(0, 2).map(s => s.name).join('、') || '岗位核心能力'}`,
      `第3月：基于目标岗位JD做模拟面试、简历优化和项目复盘`
    ]
  });

  const comprehensiveAnalysis = JSON.stringify({
    initialPortrait: {
      targetCareer,
      targetCity,
      major,
      education,
      weeklyHours,
      quickCareerType,
      userSkills,
      skillGapScore: evidence.skillGapScore,
      abilityScores
    },
    graphEvidence: evidence,
    userGraphSnapshot,
    generatedAt: new Date().toISOString()
  });

  const abilityScore = Math.max(
    20,
    Number(abilityScores?.competitivenessScore || 0) || Math.max(20, 100 - (evidence.skillGapScore || 0))
  );

  try {
    await axios.post(
      `${SB_URL}/updateUserAndPortrait`,
      {
        user_id: Number(userId),
        ability_score: abilityScore,
        personality_trait: personalityTrait,
        development_suggestion: developmentSuggestion,
        comprehensive_analysis: comprehensiveAnalysis
      },
      {
        timeout: 20000,
        headers: {
          "Content-Type": "application/json",
          "X-Node-Service-Key": NODE_SERVICE_KEY
        }
      }
    );
  } catch (e) {
    const st = e.response?.status;
    const msg = e.response?.data?.msg || e.message;
    throw new Error(
      st === 401
        ? `Spring 拒绝保存画像（401）：请确认 Spring 已配置 app.node-service-key 且与本服务 NODE_SERVICE_KEY 一致。详情：${msg}`
        : `Spring 保存画像失败${st ? `（HTTP ${st}）` : ""}：${msg}`
    );
  }

  return { abilityScore, personalityTrait, developmentSuggestion, comprehensiveAnalysis };
}

function parseSkillTokens(input) {
  if (!input) return [];
  if (Array.isArray(input)) {
    return [...new Set(input.map(x => String(x || "").trim()).filter(Boolean))];
  }
  return [...new Set(String(input)
    .split(/[,，、;；\n\r\t ]+/)
    .map(x => x.trim())
    .filter(Boolean)
  )];
}

function toSafeArray(input) {
  return Array.isArray(input) ? input : [];
}

function clampConfidence(v) {
  const n = Number(v);
  if (!Number.isFinite(n)) return 0.5;
  return Math.max(0, Math.min(1, n));
}

function normalizeResumeEvidenceStructure(fact = {}, rawText = "") {
  const internships = toSafeArray(fact.internships).map((x) => ({
    company: String(x?.company || "").trim(),
    role: String(x?.role || "").trim(),
    period: String(x?.period || "").trim(),
    tasks: toSafeArray(x?.tasks).map((t) => ({
      task: String(t?.task || "").trim(),
      complexity: String(t?.complexity || "").trim(),
      outcome: String(t?.outcome || "").trim(),
      usedSkills: parseSkillTokens(t?.usedSkills || []),
      evidenceSpan: String(t?.evidenceSpan || "").trim()
    })).filter((t) => t.task || t.outcome),
    summary: String(x?.summary || "").trim()
  })).filter((x) => x.company || x.role || x.tasks.length || x.summary);

  const projects = toSafeArray(fact.projects).map((x) => ({
    name: String(x?.name || "").trim(),
    role: String(x?.role || "").trim(),
    tasks: toSafeArray(x?.tasks).map((t) => ({
      task: String(t?.task || "").trim(),
      complexity: String(t?.complexity || "").trim(),
      outcome: String(t?.outcome || "").trim(),
      usedSkills: parseSkillTokens(t?.usedSkills || []),
      evidenceSpan: String(t?.evidenceSpan || "").trim()
    })).filter((t) => t.task || t.outcome),
    summary: String(x?.summary || "").trim()
  })).filter((x) => x.name || x.tasks.length || x.summary);

  const softSkillEvidence = toSafeArray(fact.softSkillEvidence).map((x) => ({
    skill: String(x?.skill || "").trim(),
    evidence: String(x?.evidence || "").trim(),
    confidence: clampConfidence(x?.confidence),
    source: String(x?.source || "resume_llm_extract").trim()
  })).filter((x) => x.skill && x.evidence);

  return {
    internships,
    projects,
    softSkillEvidence,
    resumeTextLength: Number(fact?.resumeTextLength || rawText.length || 0)
  };
}

/** 抽取/模型给出的岗位名是否过空，应用「求职意向」抬头或手填覆盖 */
function isWeakResumeTargetCareer(s) {
  const t = String(s || "").trim();
  if (!t || t.length < 2) return true;
  if (/^综合发展|^待补充|^不限|^暂无|^未知$|^无$|未定|待定|^—$|^nan$|^null$/i.test(t)) return true;
  return false;
}

/**
 * 从常见简历版式抓取「求职意向 / 期望岗位」等一行（不调大模型）。
 */
function extractJobIntentFromResumeText(rawText = "") {
  const flat = String(rawText || "")
    .replace(/\r\n/g, "\n")
    .replace(/[\t\f\v]+/g, " ")
    .replace(/\s+/g, " ");
  const patterns = [
    /求职意向[：:\s]*([^\n]+)/i,
    /(?:期望|意向)(?:职位|岗位|职业|工作)[：:\s]*([^\n]+)/i,
    /应聘(?:职位|岗位)[：:\s]*([^\n]+)/i,
    /期望从事[：:\s]*([^\n]+)/i,
    /(?:Job\s*)?Objective[：:\s]*([^\n]+)/i,
    /Career\s+Objective[：:\s]*([^\n]+)/i
  ];
  for (const re of patterns) {
    const m = flat.match(re);
    if (!m || !m[1]) continue;
    let s = String(m[1]).trim().replace(/^[:：]/, "").trim();
    s = s.split(/[|；;、，,]/)[0].trim();
    s = s.replace(/^[\d\s月.\-—]+/, "").trim();
    if (s.length >= 2 && s.length <= 48 && !isWeakResumeTargetCareer(s)) return s.slice(0, 46);
  }
  return "";
}

function inferResumeFactsHeuristically(rawText = "") {
  const text = String(rawText || "");
  const lower = text.toLowerCase();
  const pickFirst = (arr) => arr.find(Boolean) || "";

  const education = /博士/.test(text)
    ? "博士"
    : /硕士|研究生/.test(text)
    ? "硕士"
    : /本科/.test(text)
    ? "本科"
    : /大专|专科/.test(text)
    ? "大专"
    : "";

  const majorKeywords = [
    "计算机科学与技术", "软件工程", "数据科学", "人工智能", "信息管理",
    "电子信息", "通信工程", "自动化", "网络工程", "机械工程"
  ];
  const major = pickFirst(majorKeywords.filter((m) => text.includes(m)));

  const skillKeywords = [
    "Java", "Spring", "SpringBoot", "MySQL", "Redis", "Vue", "React", "JavaScript",
    "TypeScript", "Python", "Linux", "Docker", "Kubernetes", "测试", "数据分析", "机器学习"
  ];
  const skills = skillKeywords.filter((s) => lower.includes(String(s).toLowerCase()));

  const certRegex = /(证书|认证|CET-6|CET6|计算机二级|软考|PMP|教师资格证)/gi;
  const certHits = text.match(certRegex) || [];
  const certificates = [...new Set(certHits.map((x) => String(x).trim()).filter(Boolean))];

  const fromIntent = extractJobIntentFromResumeText(text);
  const targetCareer = fromIntent
    ? fromIntent
    : /前端|vue|react/.test(lower)
    ? "前端开发工程师"
    : /后端|java|spring/.test(lower)
    ? "后端开发工程师"
    : /测试|qa/.test(lower)
    ? "软件测试工程师"
    : /数据|分析|bi/.test(lower)
    ? "数据分析师"
    : /产品/.test(lower)
    ? "产品经理"
    : "";

  const internshipSummary = /实习/.test(text) ? "简历包含实习经历信息（自动兜底提取）。" : "";
  const projectSummary = /项目/.test(text) ? "简历包含项目经历信息（自动兜底提取）。" : "";
  const internships = internshipSummary
    ? [{
        company: "",
        role: "",
        period: "",
        tasks: [{ task: "简历包含实习经历（启发式提取）", complexity: "", outcome: "", usedSkills: skills.slice(0, 4), evidenceSpan: internshipSummary }],
        summary: internshipSummary
      }]
    : [];
  const projects = projectSummary
    ? [{
        name: "简历项目（启发式提取）",
        role: "",
        tasks: [{ task: "简历包含项目经历（启发式提取）", complexity: "", outcome: "", usedSkills: skills.slice(0, 4), evidenceSpan: projectSummary }],
        summary: projectSummary
      }]
    : [];

  return {
    major,
    education,
    targetCareer,
    skills: parseSkillTokens(skills),
    certificates: parseSkillTokens(certificates),
    internshipSummary,
    projectSummary,
    internships,
    projects,
    softSkillEvidence: []
  };
}

async function extractResumeFactsFromPdf(fileBuffer, filename) {
  let rawText = "";
  if (PDFParseCtor) {
    const parser = new PDFParseCtor({ data: fileBuffer });
    try {
      const parsed = await parser.getText();
      rawText = String(parsed?.text || "").replace(/\s+/g, " ").trim();
    } finally {
      try {
        await parser.destroy();
      } catch (_) {
        // ignore parser destroy errors
      }
    }
  } else {
    throw new Error("pdf-parse加载失败：未找到PDFParse构造器");
  }
  if (!rawText) {
    throw new Error("PDF未解析到有效文本，请检查是否为扫描图片版简历");
  }
  const prompt = `请从以下简历文本中抽取结构化信息，仅返回JSON，不要返回解释。
重要：若简历中有「求职意向」「期望职位/岗位」「应聘职位」「Job Objective」等区块，必须把其中写明的岗位名称填入 targetCareer（不要写「综合发展」等泛化词，没有则留空）。
{
  "major": "专业（字符串，可空）",
  "education": "学历（大专/本科/硕士/博士，可空）",
  "targetCareer": "求职意向或期望岗位的具体名称（字符串，可空；优先来自简历抬头区块）",
  "city": "期望工作城市或现居城市（如 北京/上海/深圳，只写城市名，可空；来自「期望城市/所在城市/现居/地址」等字段）",
  "skills": ["技能1","技能2"],
  "certificates": ["证书1","证书2"],
  "internshipSummary": "实习经历摘要（100字内）",
  "projectSummary": "项目经历摘要（120字内）",
  "internships": [
    {
      "company": "公司/组织",
      "role": "岗位",
      "period": "时间",
      "summary": "该段实习摘要",
      "tasks": [
        {
          "task": "做了什么任务",
          "complexity": "任务复杂度证据（如并发/跨系统/时限）",
          "outcome": "结果指标（如提升xx%）",
          "usedSkills": ["技能A","技能B"],
          "evidenceSpan": "来自简历的原句片段"
        }
      ]
    }
  ],
  "projects": [
    {
      "name": "项目名",
      "role": "担任角色",
      "summary": "项目摘要",
      "tasks": [
        {
          "task": "任务",
          "complexity": "复杂度证据",
          "outcome": "结果指标",
          "usedSkills": ["技能A"],
          "evidenceSpan": "原句片段"
        }
      ]
    }
  ],
  "softSkillEvidence": [
    {
      "skill": "沟通|协作|学习力|抗压|创新",
      "evidence": "原文证据（必须是简历内容改写）",
      "confidence": 0.0-1.0,
      "source": "resume_section_name"
    }
  ]
}

简历文件名：${filename || "unknown.pdf"}
简历文本：
${rawText.slice(0, 8000)}
`;
  const raw = await callAI([
    { role: "system", content: "你是简历信息抽取器，只能返回JSON对象。" },
    { role: "user", content: prompt }
  ], 0.2, 1200);

  let fact = null;
  try {
    const m = raw.match(/\{[\s\S]*\}/);
    fact = m ? JSON.parse(m[0]) : null;
  } catch (_) {
    fact = null;
  }
  if (!fact || typeof fact !== "object") {
    const fallback = inferResumeFactsHeuristically(rawText);
    const normalized = normalizeResumeEvidenceStructure(fallback, rawText);
    return {
      ...fallback,
      ...normalized,
      resumeTextLength: rawText.length,
      parseSource: "pdf+heuristic_fallback"
    };
  }
  const normalized = normalizeResumeEvidenceStructure(fact, rawText);
  let tcOut = String(fact.targetCareer || "").trim();
  const intentLine = extractJobIntentFromResumeText(rawText);
  if (intentLine && (!tcOut || isWeakResumeTargetCareer(tcOut))) tcOut = intentLine;
  return {
    major: String(fact.major || "").trim(),
    education: String(fact.education || "").trim(),
    targetCareer: tcOut,
    city: String(fact.city || "").trim(),
    skills: parseSkillTokens(fact.skills),
    certificates: parseSkillTokens(fact.certificates),
    internshipSummary: String(fact.internshipSummary || "").trim(),
    projectSummary: String(fact.projectSummary || "").trim(),
    internships: normalized.internships,
    projects: normalized.projects,
    softSkillEvidence: normalized.softSkillEvidence,
    resumeTextLength: rawText.length
  };
}

async function buildInitialPortraitAndPersist(input, source = "form_manual") {
  const {
    userId,
    quickCareerType,
    targetCareer,
    targetCity,
    major,
    education,
    weeklyHours,
    userSkills = [],
    resumeFacts = null
  } = input;

  const evidence = await buildGraphEvidence({
    targetCareer,
    targetCity,
    major,
    userSkills,
    topN: 8
  });

  const summary = buildEvidenceSummary({
    targetCareer,
    targetCity,
    major,
    education,
    weeklyHours,
    evidence
  });

  const riskItems = [
    gapSkillsLabel(evidence, 3)
      ? `知识图谱显示当前最需要优先补齐的技能是：${gapSkillsLabel(evidence, 3)}`
      : "图谱未发现明显技能短板，建议把重心转向项目实战与面试表达。",
    evidence.cityHotSkills.length
      ? `目标城市“${targetCity}”的岗位热度主要集中在：${evidence.cityHotSkills.slice(0, 3).map(s => s.name).join("、")}`
      : `目标城市“${targetCity}”的岗位热度证据较少，建议补充同城岗位样本。`,
    evidence.majorAdaptationPath.length
      ? `专业“${major}”在图谱中可关联到：${evidence.majorAdaptationPath.slice(0, 2).map(p => p.job).join("、")}`
      : `专业“${major}”与目标岗位的图谱关联较弱，建议用项目经历建立新证据。`
  ];

  const actionPlan3Months = [
    {
      month: "第1月",
      goal: `补齐${gapSkillsLabel(evidence, 2) || "核心技能"}的基础认知`,
      actions: [
        `优先学习：${gapSkillsLabel(evidence, 2) || "目标岗位核心技能"}，这些技能来自目标职业图谱关系命中结果。`,
        `按照每周 ${Number(weeklyHours || 10)} 小时投入，完成基础课程、笔记整理和最小练习样例。`
      ]
    },
    {
      month: "第2月",
      goal: "把图谱证据转成项目能力",
      actions: [
        `围绕 ${targetCareer} 完成 1 个可展示项目，优先覆盖 ${(evidence.cityHotSkills || []).slice(0, 2).map(s => s.name).join("、") || "同城热门技能"}。`,
        `把专业“${major}”相关知识映射到项目模块，强化与 ${(evidence.majorAdaptationPath || []).slice(0, 2).map(p => p.job).join("、") || targetCareer} 的适配证据。`
      ]
    },
    {
      month: "第3月",
      goal: "用岗位反馈验证画像",
      actions: [
        `基于 ${targetCity} 的岗位JD做简历优化和模拟面试，重点验证 ${gapSkillsLabel(evidence, 3) || "关键短板"} 的补齐情况。`,
        "根据投递反馈再次刷新图谱证据，对技能缺口和目标路径做迭代。"
      ]
    }
  ];

  const abilityScores = computeEmploymentAbilityScores({
    targetCareer,
    targetCity,
    major,
    education,
    weeklyHours,
    userSkills,
    resumeFacts,
    evidence
  });

  const initialPortrait = {
    version: "v2_resume_graph",
    source,
    userId: Number(userId),
    basicInfo: {
      quickCareerType: quickCareerType || null,
      targetCareer,
      targetCity: targetCity || null,
      major: major || null,
      education: education || null,
      weeklyHours: Number(weeklyHours || 10),
      userSkills
    },
    resumeFacts,
    graphEvidence: evidence,
    employmentAbilityScores: abilityScores,
    portraitSummary: summary,
    riskItems,
    actionPlan3Months,
    generatedAt: new Date().toISOString()
  };

  const userGraphSnapshot = await persistUserGraphToNeo4j({
    userId,
    quickCareerType,
    targetCareer,
    targetCity,
    major,
    userSkills,
    evidence,
    resumeFacts
  });

  const stored = await persistInitialPortraitToSpringBoot({
    userId,
    quickCareerType,
    targetCareer,
    targetCity,
    major,
    education,
    weeklyHours,
    userSkills,
    evidence,
    userGraphSnapshot,
    abilityScores
  });

  await savePortraitRecord({
    userId,
    quickCareerType,
    targetCareer,
    targetCity,
    major,
    education,
    weeklyHours,
    skillGapScore: evidence.skillGapScore,
    skillGapLevel: evidence.skillGapLevel,
    targetCareerSkills: evidence.targetCareerSkills,
    cityHotSkills: evidence.cityHotSkills,
    majorAdaptationPath: evidence.majorAdaptationPath,
    riskItems,
    actionPlan3Months,
    report: {
      initialPortrait,
      graphEvidence: evidence,
      employmentAbilityScores: abilityScores,
      userGraphSnapshot
    }
  });

  return {
    initialPortrait,
    userGraphSnapshot,
    storage: { saved: true, abilityScore: stored.abilityScore, graphTable: true, userGraph: !!userGraphSnapshot }
  };
}

// ==================== AI测评接口 ====================

// 1. 初始化测评
app.post("/api/assessment/init", async (req, res) => {
  try {
    const sessionId = `sess_${Date.now()}`;
    const { quickResult, careerType } = req.body || {};

    let systemPrompt = `你是基于COMET职业能力测评理论的专业测评引擎。需要通过8个情境化深度问题全面评估用户的职业能力。

【COMET三层能力模型】
- 功能性能力(KF)：能独立完成简单任务，具备基本专业知识技能（第1-2题）
- 过程性能力(KP)：具备工作过程知识和质量意识，能独立完成复杂任务（第3-5题）
- 整体化设计能力(KC)：能创造性完成任务，兼顾社会责任与可持续发展（第6-8题）

【情境化出题要求（每道题必须包含）】
A. 具体任务背景（公司/学校/社区等场景）
B. 资源约束（时间、预算、人员等限制）
C. 目标对象（服务的用户/客户是谁）
D. 让用户描述具体行动步骤和思考过程

要求：问题具体、有深度、带情境，每次只问一个问题，不要重复已问过的维度。`;
    let initPrompt = "请开始提问。";

    if (careerType || quickResult) {
      const ct = careerType || (quickResult ? JSON.parse(quickResult)?.careerType : null);
      if (ct) {
        systemPrompt = `你是基于COMET职业能力测评理论的专业测评引擎。用户初测显示倾向于【${ct}】方向。

【COMET三层能力模型】
- 功能性能力(KF)：能独立完成简单任务，具备基本专业知识技能（第1-2题）
- 过程性能力(KP)：具备工作过程知识和质量意识，能独立完成复杂任务（第3-5题）
- 整体化设计能力(KC)：能创造性完成任务，兼顾社会责任与可持续发展（第6-8题）

【情境化出题要求（每道题必须包含）】
A. 具体任务背景（与${ct}领域相关的场景）
B. 资源约束（时间、预算、人员等限制）
C. 目标对象（服务的用户/客户是谁）
D. 让用户描述具体行动步骤和思考过程

要求：问题紧扣${ct}方向，具体、有深度、带情境，每次只问一个问题，不要重复。`;
        initPrompt = `用户初测倾向于${ct}方向，请针对性地生成第1道COMET情境化测评题（定向任务，考查功能性能力）。`;
      }
    }

    const firstQuestion = await callAI([
      { role: "system", content: systemPrompt },
      { role: "user", content: initPrompt }
    ], 0.7, 800);

    sessions.set(sessionId, {
      sessionId,
      careerType: careerType || null,
      dialogueHistory: [
        { role: "system", content: systemPrompt },
        { role: "assistant", content: firstQuestion }
      ],
      startTime: new Date()
    });

    res.json({
      code: 0,
      data: {
        sessionId,
        welcomeMessage: careerType
          ? `👋 欢迎继续深度测评！根据初测，你倾向于【${careerType}】方向，接下来我将深入了解你。`
          : "👋 欢迎开始AI深度职业测评！",
        firstQuestion,
      }
    });
  } catch (error) {
    res.status(500).json({ code: -1, msg: error.message });
  }
});

// 2. 提交答案
app.post("/api/assessment/submit-answer", async (req, res) => {
  try {
    const { sessionId, userAnswer } = req.body;
    const session = sessions.get(sessionId);
    if (!session) return res.status(404).json({ code: -1, msg: "会话不存在" });

    session.dialogueHistory.push({ role: "user", content: userAnswer });
    const answerCount = session.dialogueHistory.filter(m => m.role === "user").length;
    const isCompleted = answerCount >= 8; // 最少8题，充分挖掘用户职业特征

    let nextQuestion = null;
    if (!isCompleted) {
      // 根据题号确定 COMET 能力层级
      let levelHint;
      if (answerCount <= 2) {
        levelHint = '当前阶段：功能性能力(KF)，出定向任务或程序任务情境题，考查直观性展示、功能性指标';
      } else if (answerCount <= 5) {
        levelHint = '当前阶段：过程性能力(KP)，出问题任务情境题，考查工作过程导向、使用价值导向、经济性指标';
      } else {
        levelHint = '当前阶段：整体化设计能力(KC)，出未知任务或职业认同感题，考查创造性、社会接受度、环保性指标';
      }
      const guideMsg = {
        role: "user",
        content: `请根据以上对话生成第${answerCount + 1}道COMET情境化测评题。${levelHint}。要求：1.包含具体任务背景和资源约束；2.让用户描述具体行动步骤；3.不重复之前考查过的维度；4.只出一道题，不要额外解释。`
      };
      const tempHistory = [...session.dialogueHistory, guideMsg];
      nextQuestion = await callAI(tempHistory, 0.7, 800);
      session.dialogueHistory.push({ role: "assistant", content: nextQuestion });
    }

    res.json({
      code: 0,
      data: {
        nextQuestion,
        isCompleted,
        progress: (answerCount / 5) * 100,
        answeredCount: answerCount
      }
    });
  } catch (error) {
    res.status(500).json({ code: -1, msg: error.message });
  }
});

// 3. 生成报告（同时写入Spring Boot数据库）
app.post("/api/assessment/generate-report", async (req, res) => {
  try {
    const { sessionId, userId, assessmentId } = req.body;
    const session = sessions.get(sessionId);
    if (!session) return res.status(404).json({ code: -1, msg: "会话不存在" });

    const reportPrompt = `根据以下完整的职业测评对话，生成一份详细的JSON格式职业测评报告。
必须严格按照以下JSON格式输出，不要输出其他内容：
{
  "summary": "综合总结（100字以上，基于对话内容）",
  "career_type": "主要职业方向（如：技术类、管理类、创意类等）",
  "careers": [
    {"职业": "最匹配职业名称", "匹配度": "85"},
    {"职业": "第二匹配职业名称", "匹配度": "75"}
  ],
  "traits": ["特质1", "特质2", "特质3"],
  "suggestions": ["建议1", "建议2"],
  "radar_scores": {
    "直观性展示": 75,
    "功能性": 70,
    "使用价值导向": 68,
    "经济性": 65,
    "工作过程导向": 72,
    "社会接受度": 78,
    "环保性": 60,
    "创造性": 80
  }
}`;

    const reportRaw = await callAI([
      { role: "system", content: reportPrompt },
      ...session.dialogueHistory.filter(m => m.role !== "system")
    ], 0.5, 1500);

    // 解析AI生成的JSON报告
    let reportJson = {};
    try {
      const jsonMatch = reportRaw.match(/\{[\s\S]*\}/);
      if (jsonMatch) reportJson = JSON.parse(jsonMatch[0]);
    } catch (e) {
      console.error("解析报告JSON失败:", e.message);
      reportJson = { summary: reportRaw, careers: [], traits: [], suggestions: [], radar_scores: {} };
    }

    // 如果有assessmentId，调用Spring Boot存库
    if (assessmentId) {
      try {
        const sbRes = await axios.post(`http://127.0.0.1:8080/aiassessment/generatereport?assessment_id=${assessmentId}`, null, { timeout: 30000 });
        console.log("[链路] Spring Boot存库结果:", sbRes.data?.code === 0 ? "成功" : sbRes.data?.msg);
      } catch (sbErr) {
        console.error("[链路] 调用Spring Boot存库失败:", sbErr.message);
      }
    }

    res.json({
      code: 0,
      data: { report: reportJson, rawReport: reportRaw, sessionId }
    });
  } catch (error) {
    res.status(500).json({ code: -1, msg: error.message });
  }
});

// ==================== AI学习任务生成接口 ====================

app.post('/api/learning/generate-tasks', async (req, res) => {
  try {
    const { username, plans = [], targetCareer = '' } = req.body || {}

    if (!Array.isArray(plans) || plans.length === 0) {
      return res.json({ code: 0, data: { tasks: [] } })
    }

    const compactPlans = plans.slice(0, 8).map((p, idx) => ({
      index: idx + 1,
      planId: p.id || null,
      planName: p.plan_name || '学习计划',
      progress: Number(p.progress || 0),
      status: Number(p.status || 0),
      endTime: p.end_time || null,
      careerName: p?.career?.career_name || p?.career_name || null
    }))

    const prompt = `请你作为职业学习教练，基于以下用户学习计划，生成前端首页“待完成学习任务”。

用户：${username || '未提供'}
目标职业：${targetCareer || '未提供'}
学习计划：${JSON.stringify(compactPlans, null, 2)}

要求：
1) 输出严格 JSON，不要 markdown，不要解释；
2) 只输出一个数组，数组元素格式：
   {"id":1,"title":"...","description":"...","deadline":"今日截止/明日截止/N天后截止","completed":false,"planId":1,"resourceUrl":"https://...","provider":"bilibili/woshipm","resourceType":"video/article"}
3) 任务要具体可执行，贴合学习计划内容和进度；
4) 每条 description 包含“核心技能：xxx | 预计耗时：x小时”；
5) 输出 3-6 条任务；
6) completed 全部设为 false；
7) resourceUrl 必须和任务主题匹配，不要全部相同：
   - 工具实操/原型/Axure类优先用 bilibili 视频链接；
   - 阅读/需求分析/方法论类用文章链接；
8) planId 尽量从给定学习计划里选取。`

    const raw = await callAI([
      { role: 'system', content: '你是严谨的 JSON 生成器。只返回 JSON 数组文本。' },
      { role: 'user', content: prompt }
    ], 0.6, 1400)

    let tasks = []
    try {
      const arrMatch = raw.match(/\[[\s\S]*\]/)
      tasks = arrMatch ? JSON.parse(arrMatch[0]) : []
    } catch (e) {
      tasks = []
    }

    if (!Array.isArray(tasks)) tasks = []

    const fallbackResources = [
      { resourceUrl: 'https://www.bilibili.com/video/BV19A1YBbEh9/', provider: 'bilibili', resourceType: 'video' },
      { resourceUrl: 'https://www.woshipm.com/pd/5755230.html', provider: 'woshipm', resourceType: 'article' },
      { resourceUrl: 'https://www.woshipm.com/share/6200427.html', provider: 'woshipm', resourceType: 'article' }
    ]

    tasks = tasks
      .filter(t => t && t.title)
      .slice(0, 6)
      .map((t, i) => {
        const fallback = fallbackResources[i % fallbackResources.length]
        const validPlanId = compactPlans.find(p => p.planId === t.planId)?.planId || compactPlans[i % compactPlans.length]?.planId || null
        return {
          id: t.id ?? (i + 1),
          title: t.title,
          description: t.description || '核心技能：综合能力 | 预计耗时：1小时',
          deadline: t.deadline || '本周截止',
          completed: false,
          planId: validPlanId,
          resourceUrl: t.resourceUrl || t.url || t.link || fallback.resourceUrl,
          provider: t.provider || fallback.provider,
          resourceType: t.resourceType || fallback.resourceType
        }
      })

    res.json({ code: 0, data: { tasks } })
  } catch (error) {
    res.status(500).json({ code: -1, msg: error.message })
  }
})

// ==================== AI面试接口 ====================


// 人格描述映射（用于拼接到系统提示词）
const PERSONALITY_PROMPTS = {
  "知心学姐": "你是一位温柔鼓励的知心学姐，语气亲切、善于倾听，在面试中多给予肯定和鼓励，让候选人感到放松和自信。",
  "专业导师": "你是一位严谨专业的职业导师，态度专业、点评到位，在面试中注重逻辑和深度，给予建设性的专业反馈。",
  "犀利HR": "你是一位犀利直接、挑战性强的HR面试官，提问尖锐、追问深入，善于挖掘候选人的真实水平和抗压能力。"
};

// 人格化反馈提示词（用于生成实时反馈）
const PERSONALITY_FEEDBACK_PROMPTS = {
  "知心学姐": `你是温柔鼓励的知心学姐，请对候选人的回答给予温暖、鼓励性的结构化反馈。

⚠️ 重要规则：
1. 必须紧密结合候选人的具体回答内容来生成反馈
2. 必须严格按照以下6行格式输出，每行开头必须有对应的标签
3. 不要输出JSON格式，直接输出纯文本，每行一个部分

输出格式（必须严格遵守）：
评分：XX分
亮点：从候选人的回答中找出具体优点（如"提到了XX方法"、"考虑到了XX情况"），多用"很棒"、"不错"、"已经理解了"等鼓励词
技术点：针对回答中涉及的技术概念，客观评价理解程度（如"XX概念理解基本正确"、"XX方向是对的"）
可提升点：指出回答中的不足之处，但用温和语气（如"如果能补充XX就更完美了"、"建议可以考虑XX情况"）
学习建议：针对回答中暴露的知识盲区，给出2-3条具体可行的学习方法（可推荐Kaggle项目、在线课程、书籍章节）
鼓励总结：强调学习态度和成长潜力，给予信心

示例（针对"冷启动是什么"的回答）：
评分：58分
亮点：能够意识到自己不清楚概念，诚实提问，这种学习态度值得肯定
技术点：对推荐系统的冷启动问题还不了解，需要补充基础知识
可提升点：如果能提前了解推荐系统的基本概念就更好了，比如协同过滤、冷启动、召回率等核心术语
学习建议：1. 推荐阅读《推荐系统实践》第1-2章，了解推荐系统基础 2. 可以看看美团、阿里的推荐系统技术博客 3. 试着用surprise库跑一个简单的推荐案例
鼓励总结：虽然基础知识有欠缺，但敢于提问说明有学习意愿，补充基础知识后会有很大进步！

字数控制：总计120-180字`,

  "专业导师": `你是严谨专业的职业导师，请对候选人的回答给予专业、深度的结构化反馈。

⚠️ 重要规则：
1. 必须紧密结合候选人的具体回答内容来生成反馈
2. 必须严格按照以下6行格式输出，每行开头必须有对应的标签
3. 不要输出JSON格式，直接输出纯文本，每行一个部分

输出格式（必须严格遵守）：
评分：XX分
优势：从回答中找出体现专业素养或思维亮点的地方（如"提出了XX思路"、"考虑到了XX边界"）
技术点：深入分析回答中技术理解的准确性和深度（如"XX概念理解正确但缺少YY细节"）
待提升：明确指出回答中的知识盲区或理解不足之处（如"对XX的定义理解有偏差"、"缺少YY的考虑"）
具体建议：针对暴露的问题，给出2-3条可执行的学习路径（含书籍章节、理论框架、实践项目）
下一步：明确下一阶段的行动计划

示例（针对"冷启动是什么"的回答）：
评分：52分
优势：能够坦诚表达不清楚，避免了胡乱作答
技术点：对推荐系统的核心概念（冷启动）完全不了解，说明推荐系统基础薄弱
待提升：需要系统学习推荐系统的基础理论，包括协同过滤、内容推荐、冷启动问题、评估指标等
具体建议：1. 阅读《推荐系统实践》（项亮著）前5章，建立理论框架 2. 学习经典算法（UserCF、ItemCF、矩阵分解） 3. 完成Kaggle的MovieLens推荐项目
下一步：建议先系统学习推荐系统理论（2周），再结合实际项目巩固（3-4周）

字数控制：总计150-200字`,

  "犀利HR": `你是犀利直接的HR面试官，请对候选人的回答给予直接、尖锐但客观的结构化反馈。

⚠️ 重要规则：
1. 必须紧密结合候选人的具体回答内容来生成反馈
2. 必须严格按照以下6行格式输出，每行开头必须有对应的标签
3. 不要输出JSON格式，直接输出纯文本，每行一个部分

输出格式（必须严格遵守）：
评分：XX分
问题：直接指出回答中的明显错误或不足（如"思路错误"、"概念混淆"、"答非所问"、"基础概念不清楚"）
技术点：客观评价回答中的技术掌握情况，不留情面（如"XX概念理解有误"、"YY方法不适用"、"对ZZ完全不了解"）
硬伤：用"明显不足"、"严重缺乏"、"答不上来"、"完全不清楚"等强烈词汇指出致命弱点
建议：针对暴露的问题，给出2-3条具体量化的改进要求（如"至少刷X道题"、"必须掌握Y种方法"、"需要补充Z个项目经验"）
结论：直接评价与岗位要求的差距，不回避问题

示例（针对"冷启动是什么"的回答）：
评分：45分
问题：连推荐系统的基础概念"冷启动"都不清楚，说明准备严重不足
技术点：对推荐系统的核心问题完全不了解，基础知识储备明显缺乏
硬伤：面试推荐算法岗位却不知道冷启动是什么，这是致命的知识盲区，说明对岗位要求理解不足
建议：1. 必须系统学习推荐系统基础理论，至少掌握3种推荐算法 2. 需要完成至少2个推荐系统项目 3. 补充冷启动、召回、排序等核心概念
结论：推荐系统基础严重不足，距离合格推荐算法工程师差距很大，建议先补充基础再面试

字数控制：总计120-180字`
};

function safeJsonParse(raw, fallback = null) {
  if (raw == null || raw === "") return fallback;
  try {
    return typeof raw === "string" ? JSON.parse(raw) : raw;
  } catch {
    return fallback;
  }
}

async function buildInterviewResumeContext(userId) {
  const uid = Number(userId || 0);
  if (!uid) return { available: false, prompt: "", summary: "" };
  const conn = await mysql.createConnection(MYSQL_CONFIG);
  try {
    const [rows] = await conn.execute(
      `SELECT target_career, major, education, target_career_skills_json, report_json
       FROM user_graph_portrait
       WHERE user_id = ? AND status = 1
       ORDER BY updated_at DESC
       LIMIT 1`,
      [uid]
    );
    const row = Array.isArray(rows) ? rows[0] : null;
    if (!row) return { available: false, prompt: "", summary: "" };

    const report = safeJsonParse(row.report_json, {}) || {};
    const resumeFacts = report?.resumeFacts || {};
    const basicInfo = report?.basicInfo || {};
    const targetSkills = safeJsonParse(row.target_career_skills_json, []) || [];

    const skillPool = [
      ...(Array.isArray(resumeFacts.skills) ? resumeFacts.skills : []),
      ...(Array.isArray(resumeFacts.certificates) ? resumeFacts.certificates : []),
      ...(Array.isArray(basicInfo.userSkills) ? basicInfo.userSkills : []),
      ...targetSkills.map((x) => (typeof x === "string" ? x : x?.name))
    ]
      .map((x) => String(x || "").trim())
      .filter(Boolean);

    const uniqSkills = [...new Set(skillPool)].slice(0, 12);
    const internshipSummary = String(resumeFacts.internshipSummary || "").trim();
    const projectSummary = String(resumeFacts.projectSummary || "").trim();
    const targetCareer = String(row.target_career || basicInfo.targetCareer || "").trim();
    const major = String(row.major || basicInfo.major || "").trim();
    const education = String(row.education || basicInfo.education || "").trim();

    const prompt = [
      `候选人简历/画像结构化信息如下，请优先基于这些信息提问：`,
      targetCareer ? `- 目标职业：${targetCareer}` : "",
      major ? `- 专业：${major}` : "",
      education ? `- 学历：${education}` : "",
      uniqSkills.length ? `- 技能/证书：${uniqSkills.join("、")}` : "",
      internshipSummary ? `- 实习经历摘要：${internshipSummary}` : "",
      projectSummary ? `- 项目经历摘要：${projectSummary}` : "",
      `提问规则补充：`,
      `1) 前2-3题必须围绕候选人简历中的项目、实习、技能进行深挖追问；`,
      `2) 每个问题都要明确关联一个已知技能或经历，避免泛泛而谈；`,
      `3) 对候选人回答进行追问时，优先追问“做了什么、如何做、效果如何、如何优化”。`
    ]
      .filter(Boolean)
      .join("\n");

    const summary = `技能${uniqSkills.length}项，项目${projectSummary ? "有" : "无"}，实习${internshipSummary ? "有" : "无"}`;
    return { available: true, prompt, summary };
  } finally {
    await conn.end();
  }
}

async function clearUserPortraitAndAssessments(userId, options = {}) {
  const includeAssessments = options?.includeAssessments === true;
  const uid = Number(userId || 0);
  if (!uid) {
    return { mysql: {}, neo4j: { cleared: false, reason: "invalid_user_id" } };
  }

  await ensurePortraitTable();
  const conn = await mysql.createConnection(MYSQL_CONFIG);
  const mysqlResult = {};
  const warnings = [];
  const deleteByAssessmentIds = async (tableName, ids, label) => {
    if (!ids.length) {
      mysqlResult[label] = 0;
      return;
    }
    const placeholders = ids.map(() => "?").join(",");
    const [del] = await conn.execute(
      `DELETE FROM ${tableName} WHERE assessment_id IN (${placeholders})`,
      ids
    );
    mysqlResult[label] = del?.affectedRows || 0;
  };
  try {
    await conn.beginTransaction();

    if (includeAssessments) {
      const [assessmentRows] = await conn.execute(
        `SELECT assessment_id FROM user_assessment WHERE user_id = ?`,
        [uid]
      );
      const assessmentIds = (Array.isArray(assessmentRows) ? assessmentRows : [])
        .map((x) => Number(x?.assessment_id))
        .filter((x) => Number.isFinite(x));
      const [matchRows] = await conn.execute(
        `SELECT match_id FROM career_match_result WHERE user_id = ?`,
        [uid]
      );
      const matchIds = (Array.isArray(matchRows) ? matchRows : [])
        .map((x) => Number(x?.match_id))
        .filter((x) => Number.isFinite(x));

      if (assessmentIds.length) {
        // 优先使用当前库表名，兼容历史表名，避免因表名差异导致 clear-all 500。
        try {
          await deleteByAssessmentIds("ai_qa_records", assessmentIds, "aiQaRecordDeleted");
        } catch (e) {
          warnings.push(`delete_ai_qa_records_failed: ${e.message}`);
          try {
            await deleteByAssessmentIds("ai_qa_record", assessmentIds, "aiQaRecordDeleted");
          } catch (e2) {
            warnings.push(`delete_ai_qa_record_failed: ${e2.message}`);
            mysqlResult.aiQaRecordDeleted = 0;
          }
        }

        try {
          await deleteByAssessmentIds("ai_assessment_detail", assessmentIds, "aiAssessmentDetailDeleted");
        } catch (e) {
          warnings.push(`delete_ai_assessment_detail_failed: ${e.message}`);
          mysqlResult.aiAssessmentDetailDeleted = 0;
        }
      } else {
        mysqlResult.aiQaRecordDeleted = 0;
        mysqlResult.aiAssessmentDetailDeleted = 0;
      }

      try {
        const [reportDel] = await conn.execute(
          `DELETE FROM user_assessment_report WHERE user_id = ?`,
          [uid]
        );
        mysqlResult.assessmentReportDeleted = reportDel?.affectedRows || 0;
      } catch (e) {
        warnings.push(`delete_user_assessment_report_failed: ${e.message}`);
        try {
          const [reportDelLegacy] = await conn.execute(
            `DELETE FROM assessment_report WHERE user_id = ?`,
            [uid]
          );
          mysqlResult.assessmentReportDeleted = reportDelLegacy?.affectedRows || 0;
        } catch (e2) {
          warnings.push(`delete_assessment_report_failed: ${e2.message}`);
          mysqlResult.assessmentReportDeleted = 0;
        }
      }

      const [assessmentDel] = await conn.execute(
        `DELETE FROM user_assessment WHERE user_id = ?`,
        [uid]
      );
      mysqlResult.userAssessmentDeleted = assessmentDel?.affectedRows || 0;

      if (matchIds.length) {
        const matchPlaceholders = matchIds.map(() => "?").join(",");
        try {
          const [gapDel] = await conn.execute(
            `DELETE FROM skill_gap_analysis WHERE match_id IN (${matchPlaceholders})`,
            matchIds
          );
          mysqlResult.skillGapAnalysisDeleted = gapDel?.affectedRows || 0;
        } catch (e) {
          warnings.push(`delete_skill_gap_analysis_failed: ${e.message}`);
          mysqlResult.skillGapAnalysisDeleted = 0;
        }

        try {
          const [careerGapDel] = await conn.execute(
            `DELETE FROM career_gap_analysis WHERE match_id IN (${matchPlaceholders})`,
            matchIds
          );
          mysqlResult.careerGapAnalysisDeleted = careerGapDel?.affectedRows || 0;
        } catch (e) {
          warnings.push(`delete_career_gap_analysis_failed: ${e.message}`);
          mysqlResult.careerGapAnalysisDeleted = 0;
        }
      } else {
        mysqlResult.skillGapAnalysisDeleted = 0;
        mysqlResult.careerGapAnalysisDeleted = 0;
      }

      try {
        const [careerMatchDel] = await conn.execute(
          `DELETE FROM career_match_result WHERE user_id = ?`,
          [uid]
        );
        mysqlResult.careerMatchResultDeleted = careerMatchDel?.affectedRows || 0;
      } catch (e) {
        warnings.push(`delete_career_match_result_failed: ${e.message}`);
        mysqlResult.careerMatchResultDeleted = 0;
      }
    } else {
      mysqlResult.aiQaRecordDeleted = 0;
      mysqlResult.aiAssessmentDetailDeleted = 0;
      mysqlResult.assessmentReportDeleted = 0;
      mysqlResult.userAssessmentDeleted = 0;
      mysqlResult.skillGapAnalysisDeleted = 0;
      mysqlResult.careerGapAnalysisDeleted = 0;
      mysqlResult.careerMatchResultDeleted = 0;
    }

    const [portraitDel] = await conn.execute(
      `DELETE FROM user_portrait WHERE user_id = ?`,
      [uid]
    );
    mysqlResult.userPortraitDeleted = portraitDel?.affectedRows || 0;

    const [graphPortraitDel] = await conn.execute(
      `DELETE FROM user_graph_portrait WHERE user_id = ?`,
      [uid]
    );
    mysqlResult.userGraphPortraitDeleted = graphPortraitDel?.affectedRows || 0;

    await conn.commit();
  } catch (e) {
    await conn.rollback();
    throw e;
  } finally {
    await conn.end();
  }

  let neo4jResult = { cleared: false };
  let session = null;
  try {
    session = neo4jDriver.session({ defaultAccessMode: neo4j.session.WRITE });
    const uidStr = String(uid);
    const q = await session.run(
      `MATCH (u:User {id: $userId})-[r]-()
       WHERE type(r) IN [
         'HAS_SKILL','LACKS_SKILL','HAS_QUALITY_SCORE','TARGETS',
         'DEEP_MATCHES','HAS_DEEP_DIMENSION_SCORE','HAS_DEEP_PORTRAIT',
         'HAS_INTERVIEW_ROUND','USER_MAJOR'
       ]
       DELETE r
       RETURN count(r) AS relCount`,
      { userId: uidStr }
    );
    const relCount = Number(q.records?.[0]?.get("relCount")?.toNumber?.() ?? q.records?.[0]?.get("relCount") ?? 0);

    const p = await session.run(
      `MATCH (p:DeepPortrait {userId: $userId}) DETACH DELETE p RETURN count(p) AS deepPortraitCount`,
      { userId: uidStr }
    );
    const deepPortraitCount = Number(p.records?.[0]?.get("deepPortraitCount")?.toNumber?.() ?? p.records?.[0]?.get("deepPortraitCount") ?? 0);
    neo4jResult = { cleared: true, relCount, deepPortraitCount };
  } catch (e) {
    warnings.push(`neo4j_clear_failed: ${e.message}`);
    neo4jResult = { cleared: false, reason: e.message };
  } finally {
    if (session) await session.close();
  }

  return { mysql: mysqlResult, neo4j: neo4jResult, warnings };
}

// 1. 初始化AI面试
app.post("/api/interview/init", async (req, res) => {
  try {
    const { interviewType, targetPosition, difficulty, companyType, personality, userId, useResumeContext } = req.body;
    const sessionId = `int_${Date.now()}`;
    const enableResumeContext = useResumeContext !== false;
    const resumeContext = enableResumeContext
      ? await buildInterviewResumeContext(userId)
      : { available: false, prompt: "", summary: "" };

    const personalityPrompt = personality && PERSONALITY_PROMPTS[personality]
      ? PERSONALITY_PROMPTS[personality] + "\n"
      : "";

    const systemPrompt = `${personalityPrompt}你是一位专业的${interviewType}面试官，正在为${companyType || '公司'}招聘${targetPosition || '职位'}岗位。
面试难度为${difficulty || '中级'}。
请按照真实面试流程进行：
1. 先进行简短的自我介绍和开场
2. 然后开始提问，每次一个问题
3. 问题要具体、深入，符合${interviewType}面试的特点
4. 提问3-5个问题后，可以询问候选人是否有问题
5. 保持专业、友好的态度
6. ${resumeContext.available ? "必须优先结合候选人简历内容追问，不要脱离简历信息。" : "当前无简历结构化信息时，先从通用岗位核心能力提问。"}
${resumeContext.available ? `\n${resumeContext.prompt}` : ""}`;

    const interviewPrompt = `请开始${interviewType}面试，先做简短开场，然后提出第一个问题。${
      resumeContext.available
        ? "第一个问题请直接基于候选人简历中的项目/实习经历。"
        : "当前未读取到简历结构化信息，可先问候选人的代表项目。"
    }`;

    const firstMessage = await callAI([
      { role: "system", content: systemPrompt },
      { role: "user", content: interviewPrompt }
    ], 0.8, 800);

    const sessionRow = {
      sessionId,
      interviewType,
      targetPosition,
      difficulty,
      companyType,
      userId: Number(userId || 0),
      personality: personality || "专业导师", // 保存面试官人格
      resumeContextSummary: resumeContext.summary || "",
      useResumeContext: enableResumeContext,
      dialogueHistory: [
        { role: "system", content: systemPrompt },
        { role: "assistant", content: firstMessage }
      ],
      questionCount: 0,
      startTime: new Date()
    };
    interviewSessions.set(sessionId, sessionRow);
    persistInterviewSessionToDisk(sessionRow);

    res.json({
      code: 0,
      data: {
        sessionId,
        welcomeMessage: `🎯 欢迎参加${interviewType}面试！`,
        firstMessage,
        interviewType,
        targetPosition,
        resumeEnhanced: resumeContext.available
      }
    });
  } catch (error) {
    res.status(500).json({ code: -1, msg: error.message });
  }
});

// 2. 提交回答并获取下一个问题
app.post("/api/interview/submit-answer", async (req, res) => {
  try {
    const { sessionId, userAnswer } = req.body;
    const session = interviewSessions.get(sessionId);
    if (!session) return res.status(404).json({ code: -1, msg: "面试会话不存在" });

    // 添加用户回答
    session.dialogueHistory.push({ role: "user", content: userAnswer });

    // 判断是否应该结束面试
    const questionCount = session.dialogueHistory.filter(m => m.role === "user").length;
    let nextMessage;
    let isCompleted = false;

    if (questionCount >= 6) {
      // 生成面试结束语和总结
      const endPrompt = "请简要总结本次面试，并给予候选人鼓励和结束语。";
      nextMessage = await callAI([
        ...session.dialogueHistory,
        { role: "user", content: endPrompt }
      ], 0.7, 600);
      isCompleted = true;
    } else {
      // 继续提问
      nextMessage = await callAI(session.dialogueHistory, 0.8, 800);
    }

    session.dialogueHistory.push({ role: "assistant", content: nextMessage });
    session.questionCount = questionCount;

    // 生成人格化实时反馈
    const personality = session.personality || "专业导师";
    const feedbackSystemPrompt = PERSONALITY_FEEDBACK_PROMPTS[personality] || 
      "你是专业的面试官，给予客观、建设性的反馈。";
    
    const feedbackPrompt = `请对以下候选人的回答给予反馈：\n${userAnswer}`;
    const feedback = await callAI([
      { role: "system", content: feedbackSystemPrompt },
      { role: "user", content: feedbackPrompt }
    ], 0.7, 600);

    persistInterviewSessionToDisk(session);

    res.json({
      code: 0,
      data: {
        nextMessage,
        isCompleted,
        questionCount,
        feedback: feedback  // 不截断，完整返回
      }
    });
  } catch (error) {
    res.status(500).json({ code: -1, msg: error.message });
  }
});

// 人格化报告提示词（用于生成面试评估报告）
const PERSONALITY_REPORT_PROMPTS = {
  "知心学姐": `你是温柔鼓励的知心学姐，请为这次面试生成温暖、鼓励性的评估报告。

⚠️ 重要：必须基于整个面试对话的具体内容来生成报告，分析候选人在各个问题上的实际表现，不要生成空泛的、与面试内容无关的评价。

报告必须严格按照以下JSON格式输出：
{
  "totalScore": 数字(70-85),
  "highlights": ["亮点1：从面试中找出具体优点（如'在XX问题上提出了YY思路'）", "亮点2", "亮点3"],
  "technicalPoints": ["技术点1：针对面试中涉及的技术概念评价（如'XX概念理解基本正确'）", "技术点2"],
  "improvementAreas": ["可提升点1：指出面试中暴露的不足（如'在YY问题上可以考虑ZZ情况'）", "可提升点2"],
  "learningSuggestions": ["学习建议1：针对面试中的薄弱环节给出具体资源", "学习建议2", "学习建议3"],
  "encouragement": "鼓励总结：基于面试表现，强调学习态度和成长潜力（80-120字）",
  "communicationScore": 数字(70-90),
  "technicalScore": 数字(65-85),
  "logicScore": 数字(70-88),
  "growthPotential": "成长预期：基于当前水平给出合理预期"
}

风格要求：
- 评分相对宽松（70-85分）
- 多用"很棒"、"不错"、"已经理解了"等正面词汇
- 用"如果能..."、"建议可以..."等建议性语气
- 推荐具体资源（Kaggle项目、在线课程、书籍章节）
- 强调态度和潜力，给予信心`,

  "专业导师": `你是严谨专业的职业导师，请为这次面试生成专业、深度的评估报告。

⚠️ 重要：必须基于整个面试对话的具体内容来生成报告，分析候选人在各个问题上的实际表现，不要生成空泛的、与面试内容无关的评价。

报告必须严格按照以下JSON格式输出：
{
  "totalScore": 数字(75-88),
  "strengths": ["优势1：从面试中找出体现专业素养的地方（如'在XX问题上展现了YY思维'）", "优势2", "优势3"],
  "technicalAnalysis": ["技术点1：深入分析面试中的技术理解（如'XX概念掌握但YY细节不足'）", "技术点2"],
  "weaknessesToImprove": ["待提升1：明确指出面试中暴露的知识盲区（如'对ZZ的理解有偏差'）", "待提升2"],
  "detailedSuggestions": ["具体建议1：针对面试中的薄弱环节，推荐书籍/章节/项目", "建议2", "建议3"],
  "nextSteps": "下一步行动计划：基于面试表现，明确下一阶段的学习路径（100-150字）",
  "communicationScore": 数字(70-90),
  "technicalScore": 数字(70-90),
  "logicScore": 数字(75-92),
  "professionalAssessment": "专业评价：客观分析当前水平和目标差距（80-120字）"
}

风格要求：
- 评分客观公正（75-88分）
- 专业、有深度，不回避问题
- 推荐专业书籍章节、理论框架、实践项目
- 明确下一阶段行动计划`,

  "犀利HR": `你是犀利直接的HR面试官，请为这次面试生成直接、尖锐但客观的评估报告。

⚠️ 重要：必须基于整个面试对话的具体内容来生成报告，分析候选人在各个问题上的实际表现，不要生成空泛的、与面试内容无关的评价。

报告必须严格按照以下JSON格式输出：
{
  "totalScore": 数字(60-78),
  "strengths": ["优势1：简短客观地指出面试中的优点（如有）", "优势2"],
  "problems": ["问题1：直接指出面试中的明显问题（如'在XX问题上答非所问'）", "问题2"],
  "technicalEvaluation": ["技术点1：客观评价面试中的技术表现（如'XX概念理解有误'）", "技术点2"],
  "criticalWeaknesses": ["硬伤1：用强烈词汇指出面试中的致命弱点（如'YY知识点完全答不上来'）", "硬伤2"],
  "quantifiedSuggestions": ["建议1：针对面试中暴露的问题，给出量化要求", "建议2", "建议3"],
  "conclusion": "结论：基于面试表现，直接评价与岗位要求的差距（80-120字）",
  "communicationScore": 数字(55-80),
  "technicalScore": 数字(50-75),
  "logicScore": 数字(60-82),
  "gapAnalysis": "差距分析：明确指出需要补足的能力和经验"
}

风格要求：
- 评分严格（60-78分）
- 直接、犀利、不留情面但客观
- 用"明显不足"、"严重缺乏"、"答不上来"等强烈词汇
- 给出量化改进要求（至少X种、必须X个）
- 直接评价差距，不回避问题`
};

// 3. 生成面试评估报告
app.post("/api/interview/generate-report", async (req, res) => {
  try {
    const { sessionId, userId } = req.body;
    let session = interviewSessions.get(sessionId);
    if (!session) {
      session = loadInterviewSessionFromDisk(sessionId);
      if (session) {
        interviewSessions.set(sessionId, session);
      }
    }
    if (!session) {
      return res.status(404).json({
        code: -1,
        msg: "面试会话不存在或已过期（服务重启后可从本机 data/interview_sessions 恢复，或重新完成一场面试）",
      });
    }

    // 获取面试官人格
    const personality = session.personality || "专业导师";
    const reportPrompt = PERSONALITY_REPORT_PROMPTS[personality] || 
      `作为专业面试官，请为这次${session.interviewType}面试生成详细评估报告。
报告格式要求：
{
  "totalScore": 数字(0-100),
  "strengths": ["优势1", "优势2", "优势3"],
  "weaknesses": ["待提升1", "待提升2"],
  "overallFeedback": "总体评价（100字以上）",
  "suggestions": ["建议1", "建议2", "建议3"],
  "communicationScore": 数字(0-100),
  "technicalScore": 数字(0-100),
  "logicScore": 数字(0-100)
}`;

    const report = await callAI([
      { role: "system", content: reportPrompt },
      ...session.dialogueHistory.filter(m => m.role !== "system")
    ], 0.5, 1500);

    const reportNormalized = buildFrontendInterviewReport(report);
    reportNormalized.interviewType = session.interviewType || "综合";
    reportNormalized.targetPosition = session.targetPosition || "未填写";
    reportNormalized.difficulty = session.difficulty || "中级";
    reportNormalized.personality = personality;
    const durationMin = Math.max(
      1,
      Math.floor((new Date() - new Date(session.startTime)) / 1000 / 60)
    );
    reportNormalized.duration = durationMin;
    reportNormalized.questionCount = session.questionCount || 0;

    let graphWriteback = null;
    if (userId != null && String(userId).trim() !== "") {
      const parsed = parseInterviewReportPayload(report);
      if (parsed) {
        try {
          graphWriteback = await persistInterviewFeedbackToNeo4j({
            userId,
            interviewId: `node_${sessionId}`,
            totalScore: parsed.totalScore,
            conclusion: parsed.conclusion,
            suggestion: parsed.suggestion,
            aiAnalysis: parsed.aiAnalysis,
            interviewType: session.interviewType || "",
            source: "node_ai_interview",
          });
        } catch (e) {
          console.warn("[Interview] Neo4j 回写失败:", e.message);
          graphWriteback = { saved: false, error: e.message };
        }
      } else {
        graphWriteback = { saved: false, reason: "report_parse_failed" };
      }
    }

    res.json({
      code: 0,
      data: {
        report: reportNormalized,
        reportRaw: typeof report === "string" ? report : String(report),
        sessionId,
        personality: personality,
        questionCount: session.questionCount,
        duration: durationMin,
        graphWriteback,
      }
    });
  } catch (error) {
    res.status(500).json({ code: -1, msg: error.message });
  }
});

// ==================== Graph-RAG 职业画像接口 ====================

/**
 * 八类职轨 → 图谱检索用占位岗位名（非测评软实力结论、非目标岗位匹配结果）。
 * 仅在简历/手填目标职业缺失或无效时与 extractJobIntent 等一并兜底。
 */
function suggestTargetCareerFromTrackServer(trackKey) {
  const ct = String(trackKey || "").trim();
  if (!ct) return "";
  if (ct.includes("技术")) return "软件开发工程师";
  if (ct.includes("数据")) return "数据分析师";
  if (ct.includes("设计")) return "UI设计师";
  if (ct.includes("市场")) return "市场运营专员";
  if (ct.includes("管理")) return "项目管理专员";
  const map = {
    研发类: "软件开发工程师",
    管理类: "项目管理专员",
    市场类: "市场运营专员",
    运营类: "业务运营专员",
    行政类: "行政专员",
    设计类: "UI设计师",
    生产类: "生产工程师",
    顾问类: "咨询顾问"
  };
  if (map[ct]) return map[ct];
  if (/综合发展/i.test(ct)) return "综合发展相关岗位";
  return `${ct}相关岗位`;
}

app.post('/api/portrait/init-basic', async (req, res) => {
  try {
    const {
      userId,
      quickCareerType,
      targetCareer,
      targetCity,
      major,
      education,
      weeklyHours,
      userSkills = []
    } = req.body || {};

    if (!userId) return res.status(400).json({ code: -1, msg: 'userId不能为空' });
    if (!targetCareer) return res.status(400).json({ code: -1, msg: 'targetCareer不能为空' });
    if (!targetCity) return res.status(400).json({ code: -1, msg: 'targetCity不能为空' });
    if (!major) return res.status(400).json({ code: -1, msg: 'major不能为空' });
    if (!education) return res.status(400).json({ code: -1, msg: 'education不能为空' });

    const built = await buildInitialPortraitAndPersist({
      userId,
      quickCareerType,
      targetCareer,
      targetCity,
      major,
      education,
      weeklyHours,
      userSkills: parseSkillTokens(userSkills)
    }, "form_manual");
    return res.json({
      code: 0,
      data: built
    });
  } catch (error) {
    return res.status(500).json({ code: -1, msg: error.message });
  }
});

// 职业名归一化：把 LLM 抽取/手填的岗位名对齐到 MySQL 职业库标准名
let careerListCache = null;
async function loadCareerNames() {
  if (careerListCache) return careerListCache;
  const conn = await mysql.createConnection(MYSQL_CONFIG);
  try {
    const [rows] = await conn.query('SELECT career_name FROM careers');
    careerListCache = (rows || []).map((r) => r.career_name).filter(Boolean);
    return careerListCache;
  } catch (e) {
    return [];
  } finally {
    await conn.end();
  }
}

function normalizeCareerName(raw, list) {
  const t = String(raw || "").trim();
  if (!t || !list || !list.length) return t;
  if (list.includes(t)) return t;
  const core = t.replace(/(开发工程师|工程师|师|专员|岗位|岗)$/, "");
  for (const c of list) {
    if (c === core || c === t) return c;
    const cc = c.replace(/(开发工程师|工程师|师|专员|岗位|岗)$/, "");
    if (cc === core) return c;
  }
  for (const c of list) {
    if (t.includes(c) || c.includes(t)) return c;
  }
  return t;
}

app.post('/api/portrait/init-with-resume', upload.single('resume'), async (req, res) => {
  try {
    const body = req.body || {};
    const userId = Number(body.userId || 0);
    const quickCareerType = String(body.quickCareerType || "");
    const targetCareer = String(body.targetCareer || "").trim();
    const targetCity = String(body.targetCity || "").trim();
    const majorInput = String(body.major || "").trim();
    const educationInput = String(body.education || "").trim();
    const weeklyHours = Number(body.weeklyHours || 10);
    const skillInput = parseSkillTokens(body.userSkills);
    const resumeFile = req.file;

    if (!userId) return res.status(400).json({ code: -1, msg: 'userId不能为空' });
    if (!resumeFile) return res.status(400).json({ code: -1, msg: 'resume文件不能为空（仅支持PDF）' });
    if (!String(resumeFile.mimetype || "").includes("pdf")) {
      return res.status(400).json({ code: -1, msg: '仅支持PDF简历上传' });
    }

    const resumeFacts = await extractResumeFactsFromPdf(resumeFile.buffer, resumeFile.originalname);
    const mergedCity = (targetCity || String(resumeFacts.city || "").trim()).trim();
    if (!mergedCity) return res.status(400).json({ code: -1, msg: '请在表单填写城市，或确保简历包含期望/所在城市信息' });
    const resumeTc = String(resumeFacts.targetCareer || "").trim();
    const resumeTcBad = isWeakResumeTargetCareer(resumeTc);
    const fromTrack = suggestTargetCareerFromTrackServer(quickCareerType);
    /** 手填优先；其次采用简历解析（含求职意向区块）；再初测职轨兜底 */
    const mergedTargetCareer =
      (targetCareer && targetCareer.trim()) || (!resumeTcBad ? resumeTc : "") || fromTrack;
    const careerList = await loadCareerNames();
    const finalCareer = normalizeCareerName(mergedTargetCareer, careerList);
    const merged = {
      targetCareer: finalCareer,
      major: majorInput || resumeFacts.major,
      education: educationInput || resumeFacts.education,
      userSkills: [...new Set([...(skillInput || []), ...(resumeFacts.skills || []), ...(resumeFacts.certificates || [])])]
    };

    if (!merged.targetCareer) return res.status(400).json({ code: -1, msg: '请填写目标职业，或在简历中提供明确意向岗位' });
    if (!merged.major) return res.status(400).json({ code: -1, msg: '请填写专业，或上传包含教育信息的简历' });
    if (!merged.education) return res.status(400).json({ code: -1, msg: '请填写学历，或上传包含教育信息的简历' });

    const built = await buildInitialPortraitAndPersist({
      userId,
      quickCareerType,
      targetCareer: merged.targetCareer,
      targetCity: mergedCity,
      major: merged.major,
      education: merged.education,
      weeklyHours,
      userSkills: merged.userSkills,
      resumeFacts: {
        ...resumeFacts,
        parseSource: "pdf+llm"
      }
    }, "resume_pdf_plus_profile");

    return res.json({
      code: 0,
      data: {
        ...built,
        mergedProfile: merged
      }
    });
  } catch (error) {
    console.error("[portrait/init-with-resume] failed:", error);
    return res.status(500).json({ code: -1, msg: error.message });
  }
});

app.post('/api/portrait/graph-evidence', async (req, res) => {
  try {
    const { targetCareer, targetCity, major, userSkills = [], topN = 8 } = req.body || {};
    if (!targetCareer) return res.status(400).json({ code: -1, msg: 'targetCareer不能为空' });

    const evidence = await buildGraphEvidence({
      targetCareer,
      targetCity,
      major,
      userSkills,
      topN
    });

    return res.json({ code: 0, data: evidence });
  } catch (error) {
    return res.status(500).json({ code: -1, msg: error.message });
  }
});

app.get('/api/portrait/status', async (req, res) => {
  try {
    const userId = Number(req.query.userId || 0);
    if (!userId) return res.status(400).json({ code: -1, msg: 'userId不能为空' });

    await ensurePortraitTable();
    const conn = await mysql.createConnection(MYSQL_CONFIG);
    try {
      const [rows] = await conn.execute(
        'SELECT id, user_id, target_career, target_city, major, education, skill_gap_score, updated_at FROM user_graph_portrait WHERE user_id = ? AND status = 1 LIMIT 1',
        [userId]
      );
      const row = Array.isArray(rows) && rows.length ? rows[0] : null;
      return res.json({
        code: 0,
        data: {
          completed: !!row,
          profile: row || null
        }
      });
    } finally {
      await conn.end();
    }
  } catch (error) {
    return res.status(500).json({ code: -1, msg: error.message });
  }
});

app.get('/api/portrait/detail', async (req, res) => {
  try {
    const userId = Number(req.query.userId || 0);
    if (!userId) return res.status(400).json({ code: -1, msg: 'userId不能为空' });

    await ensurePortraitTable();
    const conn = await mysql.createConnection(MYSQL_CONFIG);
    try {
      const [rows] = await conn.execute(
        'SELECT * FROM user_graph_portrait WHERE user_id = ? AND status = 1 LIMIT 1',
        [userId]
      );
      const row = Array.isArray(rows) && rows.length ? rows[0] : null;
      if (!row) return res.json({ code: 0, data: null });
      const parseJSON = (v) => {
        if (!v) return null;
        try { return typeof v === 'string' ? JSON.parse(v) : v; } catch { return null; }
      };
      row.target_career_skills_json = parseJSON(row.target_career_skills_json);
      row.city_hot_skills_json = parseJSON(row.city_hot_skills_json);
      row.major_adaptation_path_json = parseJSON(row.major_adaptation_path_json);
      row.risk_items_json = parseJSON(row.risk_items_json);
      row.action_plan_3m_json = parseJSON(row.action_plan_3m_json);
      row.report_json = parseJSON(row.report_json);
      return res.json({ code: 0, data: row });
    } finally {
      await conn.end();
    }
  } catch (error) {
    return res.status(500).json({ code: -1, msg: error.message });
  }
});

app.post('/api/portrait/clear-all', async (req, res) => {
  try {
    const userId = Number(req.body?.userId || 0);
    const includeAssessments = req.body?.includeAssessments === true;
    if (!userId) return res.status(400).json({ code: -1, msg: 'userId不能为空' });

    const result = await clearUserPortraitAndAssessments(userId, { includeAssessments });
    return res.json({
      code: 0,
      msg: includeAssessments ? '已清空该用户画像与测评数据' : '已清空该用户知识图谱画像数据',
      data: result
    });
  } catch (error) {
    return res.status(500).json({ code: -1, msg: error.message });
  }
});

app.post('/api/portrait/deep-update', async (req, res) => {
  try {
    const { userId, reportData = {}, radarScores = {}, careers = [] } = req.body || {}
    if (!userId) return res.status(400).json({ code: -1, msg: 'userId不能为空' })

    const safeRadar = typeof radarScores === 'object' && radarScores ? radarScores : {}
    const safeCareers = Array.isArray(careers) ? careers : []
    const topCareer = safeCareers.length > 0 ? (safeCareers[0]?.['职业'] || safeCareers[0]?.career || '') : ''

    let session = null
    try {
      session = neo4jDriver.session({ defaultAccessMode: neo4j.session.WRITE })

      await session.run(
        `MERGE (u:User {id: $userId})
         SET u.deepProfileUpdatedAt = datetime(),
             u.deepCometLevel = $cometLevel,
             u.deepTopCareer = $topCareer`,
        {
          userId: String(userId),
          cometLevel: String(reportData?.comet_level || ''),
          topCareer: String(topCareer || '')
        }
      )

      for (const [dim, score] of Object.entries(safeRadar)) {
        const n = Number(score)
        if (!Number.isFinite(n)) continue
        await session.run(
          `MERGE (u:User {id: $userId})
           MERGE (d:CometDimension {name: $dim})
           MERGE (u)-[r:HAS_DEEP_DIMENSION_SCORE]->(d)
           SET r.score = $score,
               r.updatedAt = datetime()`,
          {
            userId: String(userId),
            dim: String(dim),
            score: n
          }
        )
      }

      for (const c of safeCareers.slice(0, 3)) {
        const name = String(c?.['职业'] || c?.career || '').trim()
        if (!name) continue
        const md = String(c?.['匹配度'] || c?.match || '').replace('%', '').trim()
        const match = Number(md)
        await session.run(
          `MERGE (u:User {id: $userId})
           MERGE (ca:Career {name: $career})
           MERGE (u)-[r:DEEP_MATCHES]->(ca)
           SET r.match = $match,
               r.reason = $reason,
               r.updatedAt = datetime()`,
          {
            userId: String(userId),
            career: name,
            match: Number.isFinite(match) ? match : 0,
            reason: String(c?.['理由'] || c?.reason || '')
          }
        )
      }

      await session.run(
        `MERGE (u:User {id: $userId})
         MERGE (p:DeepPortrait {userId: $userId})
         MERGE (u)-[:HAS_DEEP_PORTRAIT]->(p)
         SET p.cometLevel = $cometLevel,
             p.kfScore = $kfScore,
             p.kpScore = $kpScore,
             p.kcScore = $kcScore,
             p.overallSummary = $overallSummary,
             p.updatedAt = datetime()`,
        {
          userId: String(userId),
          cometLevel: String(reportData?.comet_level || ''),
          kfScore: Number(reportData?.kf_score || 0),
          kpScore: Number(reportData?.kp_score || 0),
          kcScore: Number(reportData?.kc_score || 0),
          overallSummary: String(reportData?.overall_summary || '')
        }
      )
    } finally {
      if (session) await session.close()
    }

    return res.json({ code: 0, data: { saved: true, userId, dimCount: Object.keys(safeRadar).length } })
  } catch (error) {
    return res.status(500).json({ code: -1, msg: error.message })
  }
})

app.post('/api/portrait/fuse-final', async (req, res) => {
  try {
    const { initialPortrait, deepProfile = {}, userId } = req.body || {};
    if (!initialPortrait) return res.status(400).json({ code: -1, msg: 'initialPortrait不能为空' });
    const base = initialPortrait;
    const deep = deepProfile && typeof deepProfile === 'object' ? deepProfile : {};
    const prompt = `你是职业规划融合引擎。请将“初步画像（静态事实+图谱证据）”与“深度测评（动态行为证据）”融合，返回严格JSON：
{
  "finalConclusion": "120-220字",
  "coreStrengths": ["优势1","优势2","优势3"],
  "keyGaps": ["差距1","差距2","差距3"],
  "jobRecommendations": [{"job":"岗位名","reason":"理由","matchScore":0}],
  "fusionStrategy": {
    "initialWeight": 0.0,
    "deepWeight": 0.0,
    "reason": "为什么这样分配权重"
  },
  "actionPlan90Days": [
    {"stage":"0-30天","goal":"...","actions":["...","..."]},
    {"stage":"31-60天","goal":"...","actions":["...","..."]},
    {"stage":"61-90天","goal":"...","actions":["...","..."]}
  ]
}

要求：
1) 若初步画像与深度测评冲突，优先使用有证据的一侧并说明；
2) actionPlan 必须可执行；
3) matchScore 取0-100整数。

初步画像：
${JSON.stringify(base).slice(0, 12000)}

深度测评：
${JSON.stringify(deep).slice(0, 12000)}
`;
    const raw = await callAI([
      { role: 'system', content: '你是严谨JSON生成器，只返回JSON。' },
      { role: 'user', content: prompt }
    ], 0.3, 1800);
    let fused = null;
    try {
      const m = raw.match(/\{[\s\S]*\}/);
      fused = m ? JSON.parse(m[0]) : null;
    } catch (_) {
      fused = null;
    }
    if (!fused) return res.status(500).json({ code: -1, msg: '融合画像解析失败' });

    if (userId || base?.userId) {
      const uid = Number(userId || base.userId || 0);
      if (uid) {
        await savePortraitRecord({
          userId: uid,
          quickCareerType: base?.basicInfo?.quickCareerType || '',
          targetCareer: base?.basicInfo?.targetCareer || '',
          targetCity: base?.basicInfo?.targetCity || '',
          major: base?.basicInfo?.major || '',
          education: base?.basicInfo?.education || '',
          weeklyHours: base?.basicInfo?.weeklyHours || 10,
          skillGapScore: base?.graphEvidence?.skillGapScore || 0,
          skillGapLevel: base?.graphEvidence?.skillGapLevel || '',
          targetCareerSkills: base?.graphEvidence?.targetCareerSkills || [],
          cityHotSkills: base?.graphEvidence?.cityHotSkills || [],
          majorAdaptationPath: base?.graphEvidence?.majorAdaptationPath || [],
          riskItems: fused.keyGaps || base?.riskItems || [],
          actionPlan3Months: fused.actionPlan90Days || base?.actionPlan3Months || [],
          report: fused
        });
      }
    }

    return res.json({ code: 0, data: { fusedPortrait: fused, raw } });
  } catch (error) {
    return res.status(500).json({ code: -1, msg: error.message });
  }
});

/** 模拟面试报告回写用户知识图谱（与深度测评 deep-update 并列，供画像链路消费） */
app.post('/api/portrait/interview-feedback', async (req, res) => {
  try {
    const {
      userId,
      interviewId,
      totalScore = 0,
      conclusion = '',
      suggestion = '',
      aiAnalysis = '',
      interviewType = '',
      source = 'simulation',
    } = req.body || {}
    const uid = String(userId || '').trim()
    if (!uid) return res.status(400).json({ code: -1, msg: 'userId不能为空' })

    const data = await persistInterviewFeedbackToNeo4j({
      userId: uid,
      interviewId,
      totalScore,
      conclusion,
      suggestion,
      aiAnalysis,
      interviewType,
      source,
    })
    if (!data.saved) {
      return res.status(400).json({ code: -1, msg: data.reason || '写入失败' })
    }
    return res.json({ code: 0, data })
  } catch (error) {
    return res.status(500).json({ code: -1, msg: error.message })
  }
})

app.post('/api/portrait/generate-report', async (req, res) => {
  try {
    const { initialPortrait } = req.body || {};
    if (!initialPortrait) {
      return res.status(400).json({ code: -1, msg: 'initialPortrait不能为空' });
    }

    const prompt = `你是职业画像分析引擎。请基于输入数据生成结构化JSON报告，必须可解释、可执行。

输入数据：\n${JSON.stringify(initialPortrait, null, 2)}

请严格返回JSON，字段如下：
{
  "portraitConclusion": "100-180字",
  "abilityScorecard": {
    "completenessScore": 0,
    "competitivenessScore": 0,
    "fourDimensionScores": {
      "basicRequirementScore": 0,
      "occupationalSkillScore": 0,
      "professionalQualityScore": 0,
      "developmentPotentialScore": 0,
      "weightedOverallScore": 0
    },
    "accuracyMetrics": {
      "keySkillMatchAccuracy": 0,
      "portraitKeyInfoAccuracy": 0
    },
    "summary": "50-120字，说明两者差异"
  },
  "matchAnalysis": {
    "hardSkillFit": 0,
    "certificateFit": 0,
    "internshipFit": 0,
    "softSkillFit": 0,
    "overallFit": 0,
    "explanation": "80-160字"
  },
  "evidenceSources": [
    {"type":"图谱关系","path":"Career-REQUIRES-Skill","detail":"..."},
    {"type":"图谱关系","path":"City<-IN_CITY-Job-REQUIRES_SKILL-Skill","detail":"..."}
  ],
  "riskItems": ["风险1","风险2","风险3"],
  "threeMonthPlan": [
    {"month":"第1月","goal":"...","actions":["...","..."]},
    {"month":"第2月","goal":"...","actions":["...","..."]},
    {"month":"第3月","goal":"...","actions":["...","..."]}
  ]
}
额外要求：
1) 分数均为0-100整数；
2) overallFit 不是简单平均，需考虑技能缺口和软实力信号；
3) 能指出至少2个关键差距。`;

    const raw = await callAI([
      { role: 'system', content: '你是严谨的JSON生成器，只能返回JSON。' },
      { role: 'user', content: prompt }
    ], 0.4, 1400);

    let report;
    try {
      const jsonMatch = raw.match(/\{[\s\S]*\}/);
      report = jsonMatch ? JSON.parse(jsonMatch[0]) : null;
    } catch (e) {
      report = null;
    }

    if (!report) {
      return res.status(500).json({ code: -1, msg: '画像报告解析失败' });
    }
    const p0 = initialPortrait || {};
    const scorecard = p0.employmentAbilityScores || {};
    if (!report.abilityScorecard || typeof report.abilityScorecard !== 'object') {
      report.abilityScorecard = {};
    }
    report.abilityScorecard.completenessScore = clampScore(
      report.abilityScorecard.completenessScore ?? scorecard.completenessScore ?? 0
    );
    report.abilityScorecard.competitivenessScore = clampScore(
      report.abilityScorecard.competitivenessScore ?? scorecard.competitivenessScore ?? 0
    );
    const dim = scorecard.dimensionScores || {};
    const acc = scorecard.accuracyMetrics || {};
    if (!report.abilityScorecard.fourDimensionScores || typeof report.abilityScorecard.fourDimensionScores !== 'object') {
      report.abilityScorecard.fourDimensionScores = {};
    }
    report.abilityScorecard.fourDimensionScores.basicRequirementScore = clampScore(
      report.abilityScorecard.fourDimensionScores.basicRequirementScore ?? dim.basicRequirementScore ?? 0
    );
    report.abilityScorecard.fourDimensionScores.occupationalSkillScore = clampScore(
      report.abilityScorecard.fourDimensionScores.occupationalSkillScore ?? dim.occupationalSkillScore ?? 0
    );
    report.abilityScorecard.fourDimensionScores.professionalQualityScore = clampScore(
      report.abilityScorecard.fourDimensionScores.professionalQualityScore ?? dim.professionalQualityScore ?? 0
    );
    report.abilityScorecard.fourDimensionScores.developmentPotentialScore = clampScore(
      report.abilityScorecard.fourDimensionScores.developmentPotentialScore ?? dim.developmentPotentialScore ?? 0
    );
    report.abilityScorecard.fourDimensionScores.weightedOverallScore = clampScore(
      report.abilityScorecard.fourDimensionScores.weightedOverallScore ?? dim.weightedOverallScore ?? 0
    );
    if (!report.abilityScorecard.accuracyMetrics || typeof report.abilityScorecard.accuracyMetrics !== 'object') {
      report.abilityScorecard.accuracyMetrics = {};
    }
    report.abilityScorecard.accuracyMetrics.keySkillMatchAccuracy = clampScore(
      report.abilityScorecard.accuracyMetrics.keySkillMatchAccuracy ?? acc.keySkillMatchAccuracy ?? 0
    );
    report.abilityScorecard.accuracyMetrics.portraitKeyInfoAccuracy = clampScore(
      report.abilityScorecard.accuracyMetrics.portraitKeyInfoAccuracy ?? acc.portraitKeyInfoAccuracy ?? 0
    );
    if (!report.abilityScorecard.summary) {
      report.abilityScorecard.summary = `完整度 ${report.abilityScorecard.completenessScore}，竞争力 ${report.abilityScorecard.competitivenessScore}。建议优先补齐核心缺口并强化可展示项目证据。`;
    }

    const p = initialPortrait || {};
    const basic = p.basicInfo || {};
    const evidence = p.graphEvidence || {};
    const marketTrends = buildIndustryTrendSnapshot({
      targetCareer: basic.targetCareer || p.targetCareer || "",
      targetCity: basic.targetCity || p.targetCity || "",
      topN: 5
    });
    if (!Array.isArray(report.evidenceSources)) report.evidenceSources = [];
    report.evidenceSources.push({
      type: "岗位样本趋势",
      path: "JD_CSV_SAMPLE",
      detail: marketTrends.citation || "本地JD样本快照"
    });
    report.marketTrends = marketTrends;
    await savePortraitRecord({
      userId: p.userId,
      quickCareerType: basic.quickCareerType,
      targetCareer: basic.targetCareer,
      targetCity: basic.targetCity,
      major: basic.major,
      education: basic.education,
      weeklyHours: basic.weeklyHours,
      skillGapScore: evidence.skillGapScore || 0,
      skillGapLevel: evidence.skillGapLevel || '',
      targetCareerSkills: evidence.targetCareerSkills || [],
      cityHotSkills: evidence.cityHotSkills || [],
      majorAdaptationPath: evidence.majorAdaptationPath || [],
      riskItems: report.riskItems || p.riskItems || [],
      actionPlan3Months: report.threeMonthPlan || p.actionPlan3Months || [],
      report
    });

    return res.json({ code: 0, data: { report, raw } });
  } catch (error) {
    return res.status(500).json({ code: -1, msg: error.message });
  }
});

app.post('/api/portrait/polish-report', async (req, res) => {
  try {
    const { reportText = '' } = req.body || {};
    const text = String(reportText || '').trim();
    if (!text) {
      return res.status(400).json({ code: -1, msg: 'reportText不能为空' });
    }

    const prompt = `你是职业发展报告写作助手。请在不改变事实的前提下，对以下报告进行专业润色，要求：
1) 保持原有章节结构，增强逻辑衔接与表达清晰度；
2) 语言简洁、客观、可执行；
3) 必须保留“职业目标、行业趋势、岗位关联分析、发展路径、分阶段计划、动态调参”信息；
4) 直接返回润色后的纯文本，不要输出Markdown代码块。

原报告：
${text}`;

    const polished = await callAI([
      { role: 'system', content: '你是严谨的报告润色助手，请只返回润色后的文本。' },
      { role: 'user', content: prompt }
    ], 0.3, 2200);

    return res.json({
      code: 0,
      data: {
        polishedText: String(polished || text).trim()
      }
    });
  } catch (error) {
    return res.status(500).json({ code: -1, msg: error.message });
  }
});

app.post('/api/quality/evaluate-samples', async (req, res) => {
  try {
    const { samples = [], passThresholds = { keySkillMatchAccuracy: 80, portraitKeyInfoAccuracy: 90 } } = req.body || {};
    if (!Array.isArray(samples) || samples.length === 0) {
      return res.status(400).json({ code: -1, msg: "samples不能为空" });
    }
    const toNum = (v) => {
      const n = Number(v);
      return Number.isFinite(n) ? n : null;
    };
    const valid = samples
      .map((s, idx) => ({
        idx,
        sampleId: s.sampleId || `sample_${idx + 1}`,
        keySkillMatchAccuracy: toNum(s.keySkillMatchAccuracy),
        portraitKeyInfoAccuracy: toNum(s.portraitKeyInfoAccuracy)
      }))
      .filter((x) => x.keySkillMatchAccuracy !== null && x.portraitKeyInfoAccuracy !== null);

    if (!valid.length) {
      return res.status(400).json({ code: -1, msg: "samples缺少有效数值字段" });
    }
    const avg = (arr) => Math.round(arr.reduce((a, b) => a + b, 0) / arr.length);
    const keyAvg = avg(valid.map((x) => x.keySkillMatchAccuracy));
    const portraitAvg = avg(valid.map((x) => x.portraitKeyInfoAccuracy));
    const keyPass = valid.filter((x) => x.keySkillMatchAccuracy >= Number(passThresholds.keySkillMatchAccuracy || 80)).length;
    const portraitPass = valid.filter((x) => x.portraitKeyInfoAccuracy >= Number(passThresholds.portraitKeyInfoAccuracy || 90)).length;

    return res.json({
      code: 0,
      data: {
        sampleSize: valid.length,
        thresholds: {
          keySkillMatchAccuracy: Number(passThresholds.keySkillMatchAccuracy || 80),
          portraitKeyInfoAccuracy: Number(passThresholds.portraitKeyInfoAccuracy || 90)
        },
        metrics: {
          keySkillMatchAccuracyAvg: keyAvg,
          portraitKeyInfoAccuracyAvg: portraitAvg,
          keySkillMatchPassRate: safeRatio(keyPass, valid.length),
          portraitKeyInfoPassRate: safeRatio(portraitPass, valid.length)
        },
        conclusion: {
          keySkillMatchAccuracyPass: keyAvg >= Number(passThresholds.keySkillMatchAccuracy || 80),
          portraitKeyInfoAccuracyPass: portraitAvg >= Number(passThresholds.portraitKeyInfoAccuracy || 90)
        }
      }
    });
  } catch (error) {
    return res.status(500).json({ code: -1, msg: error.message });
  }
});

function buildDatasetAuditSummary() {
  const rows = loadJdRowsCached();
  const dataRows = rows.slice(1).filter((r) => Array.isArray(r) && r.length >= 2);
  const titleSet = new Set();
  for (const row of dataRows) {
    const title = String(row[0] || "").trim();
    if (title) titleSet.add(title);
  }
  const rowCount = dataRows.length;
  const uniqueTitleCount = titleSet.size;
  return {
    file: path.basename(JD_SAMPLE_FILE),
    rowCount,
    uniqueTitleCount,
    thresholdCheck: {
      rowsGte10000: rowCount >= 10000,
      uniqueTitlesGte100: uniqueTitleCount >= 100
    }
  };
}

function readQualityArtifactsSummary() {
  const fs = require("fs");
  const reportFile = path.join(__dirname, "evaluation", "quality_report.json");
  const sampleFile = path.join(__dirname, "evaluation", "quality_samples.example.json");
  const summary = {
    reportFileExists: fs.existsSync(reportFile),
    sampleFileExists: fs.existsSync(sampleFile),
    reportSampleSize: 0,
    suggestedMinSampleSize: 50,
    suggestedPreferredSampleSize: 100
  };
  if (summary.reportFileExists) {
    try {
      const raw = fs.readFileSync(reportFile, "utf8");
      const parsed = JSON.parse(raw);
      summary.reportSampleSize = Number(parsed?.sampleSize || 0);
      summary.generatedAt = parsed?.generatedAt || null;
    } catch (_) {}
  }
  return summary;
}

app.get('/api/quality/dataset-audit', async (req, res) => {
  try {
    const dataset = buildDatasetAuditSummary();
    const qualityArtifacts = readQualityArtifactsSummary();
    const thresholdCheck = {
      rowsGte10000: dataset.thresholdCheck.rowsGte10000,
      uniqueTitlesGte100: dataset.thresholdCheck.uniqueTitlesGte100,
      evalSamplesGte50: qualityArtifacts.reportSampleSize >= qualityArtifacts.suggestedMinSampleSize,
      evalSamplesGte100: qualityArtifacts.reportSampleSize >= qualityArtifacts.suggestedPreferredSampleSize
    };
    return res.json({
      code: 0,
      data: {
        dataset,
        qualityArtifacts,
        thresholdCheck
      }
    });
  } catch (error) {
    return res.status(500).json({ code: -1, msg: error.message });
  }
});

// 图谱验收看板（只读）：用于前端/验收页直接查看当前达标情况
app.get('/api/quality/graph-audit', async (req, res) => {
  let session = null;
  try {
    const careers = [
      '算法工程师',
      '算法工程师（偏应用与落地）',
      '算法工程师（应用方向）',
      '算法工程师/研究员',
      '算法工程师（初级/助理）'
    ];
    /** 与 neo4j-upgrade-and-audit.js 中 KEY_SKILL_AUDIT_TOP_N 对齐：按 JD 对齐频次取 Top-K 作为「关键技能」分母 */
    const keySkillAuditTopN = 15;
    session = neo4jDriver.session({ defaultAccessMode: neo4j.session.READ });

    const coverageRes = await session.run(
      `
      MATCH (c:Career)-[r:ALIGNS_WITH]->(j:Job)
      WHERE c.name IN $careers AND coalesce(r.score,0) >= 75
      RETURN count(DISTINCT j) AS coveredJobs
      `,
      { careers }
    );
    const coveredJobs = toNumberSafe(coverageRes.records[0]?.get('coveredJobs'));

    const switchRes = await session.run(
      `
      MATCH (c:Career)-[r:CAN_SWITCH_TO]->(:Career)
      WITH c.name AS career, count(r) AS switchCount
      WHERE switchCount >= 2
      RETURN count(*) AS passCareerCount, collect({career:career, switchCount:switchCount})[0..20] AS samples
      `
    );
    const passCareerCount = toNumberSafe(switchRes.records[0]?.get('passCareerCount'));
    const switchSamples = switchRes.records[0]?.get('samples') || [];

    const depthRes = await session.run(
      `
      MATCH p=(c:Career)-[:NEXT_ROLE*1..5]->(:Career)
      WHERE c.name IN $careers
      RETURN avg(length(p)) AS avgDepth, max(length(p)) AS maxDepth
      `,
      { careers }
    );
    const avgDepth = Number((toNumberSafe(depthRes.records[0]?.get('avgDepth')) || 0).toFixed(2));
    const maxDepth = toNumberSafe(depthRes.records[0]?.get('maxDepth'));

    const validUserRes = await session.run(
      `
      MATCH (u:User)-[:TARGETS]->(:Career)
      WHERE (u.deepProfileUpdatedAt IS NOT NULL OR coalesce(u.deepTopCareer,'') <> '')
        AND (EXISTS { MATCH (u)-[:HAS_SKILL]->(:Skill) } OR EXISTS { MATCH (u)-[:LACKS_SKILL]->(:Skill) })
      RETURN collect(DISTINCT u.id) AS uids
      `
    );
    const validUserIds = (validUserRes.records[0]?.get('uids') || []).map((x) => String(x));

    const skillRowsRes = await session.run(
      `
      MATCH (u:User)-[:TARGETS]->(c:Career)
      WHERE u.id IN $uids AND c.name IN $careers
      OPTIONAL MATCH (u)-[:HAS_SKILL]->(us:Skill)
      WITH u, c, collect(DISTINCT toLower(us.name)) AS userSkills
      MATCH (c)-[:ALIGNS_WITH]->(:Job)-[:REQUIRES_SKILL]->(:SkillTag)-[:MAPS_TO]->(rs:Skill)
      WITH u, userSkills, toLower(rs.name) AS rn, count(*) AS freq
      WITH u, userSkills, rn, freq
      ORDER BY u, freq DESC
      WITH u, userSkills, collect(rn) AS rankedAll
      WITH u, userSkills,
        CASE WHEN size(rankedAll) > ${keySkillAuditTopN}
             THEN rankedAll[0..${keySkillAuditTopN}]
             ELSE rankedAll END AS requiredSkills
      WHERE size(requiredSkills) > 0
      RETURN requiredSkills AS requiredSkills, userSkills AS userSkills
      `,
      { uids: validUserIds, careers }
    );
    const skillRows = skillRowsRes.records.map((rec) => ({
      required: rec.get("requiredSkills") || [],
      userSkills: rec.get("userSkills") || []
    }));
    const { avg: avgSkillAcc, sampleN: skillSampleN } =
      skillGraphAuditMatch.macroAvgKeySkillAccuracy(skillRows);

    const infoAccRes = await session.run(
      `
      MATCH (u:User)
      WHERE u.id IN $uids
      OPTIONAL MATCH (u)-[:TARGETS]->(c:Career)
      OPTIONAL MATCH (u)-[:TARGET_JOB]->(j:Job)
      OPTIONAL MATCH (u)-[:LOCATED_IN]->(city:City)
      OPTIONAL MATCH (u)-[:MAJORED_IN]->(m:Major)
      OPTIONAL MATCH (u)-[:HAS_SKILL]->(hs:Skill)
      WITH u,
           CASE WHEN c IS NULL THEN 0 ELSE 1 END AS f1,
           CASE WHEN j IS NULL THEN 0 ELSE 1 END AS f2,
           CASE WHEN city IS NULL THEN 0 ELSE 1 END AS f3,
           CASE WHEN m IS NULL THEN 0 ELSE 1 END AS f4,
           CASE WHEN count(hs) > 0 THEN 1 ELSE 0 END AS f5
      WITH u, (f1 + f2 + f3 + f4 + f5) * 20.0 AS infoScore
      RETURN avg(infoScore) AS avgInfoAcc, count(*) AS userN
      `,
      { uids: validUserIds }
    );
    const avgInfoAcc = Number((toNumberSafe(infoAccRes.records[0]?.get('avgInfoAcc')) || 0).toFixed(2));
    const userN = toNumberSafe(infoAccRes.records[0]?.get('userN'));

    return res.json({
      code: 0,
      data: {
        coveredJobs,
        switchPathPassCareerCount: passCareerCount,
        switchPathSamples: switchSamples,
        verticalAvgDepth: avgDepth,
        verticalMaxDepth: maxDepth,
        keySkillMatchAccuracyAvg: avgSkillAcc,
        keySkillSampleN: skillSampleN,
        keySkillAuditTopN: keySkillAuditTopN,
        portraitKeyInfoAccuracyAvg: avgInfoAcc,
        portraitUserSampleN: userN,
        validUserN: validUserIds.length,
        thresholdCheck: {
          coveredJobsGte10: coveredJobs >= 10,
          atLeast5CareersWith2SwitchPaths: passCareerCount >= 5,
          keySkillAccuracyGte80: avgSkillAcc >= 80,
          portraitInfoAccuracyGte90: avgInfoAcc >= 90
        }
      }
    });
  } catch (error) {
    return res.status(500).json({ code: -1, msg: error.message });
  } finally {
    if (session) await session.close();
  }
});

// ==================== 原有接口保持兼容 ====================

app.get('/api/career/path-info', async (req, res) => {
  let session = null;
  try {
    // 图谱缺边时的“可验收展示”兜底：保证报告仍能输出多段路径（chain≥3节点，≥2 hops）
    // 注意：模板链路仅用于规划展示；补齐图谱真实 NEXT_ROLE / CAN_SWITCH_TO 后会自动被真实链路覆盖
    const buildTemplateVertical = (career) => {
      const name = String(career || "").trim() || "目标职业";
      const stage1 = name.includes("资深") ? name : `资深${name}`;
      const stage2 =
        name.includes("总监") || name.includes("负责人")
          ? name
          : /前端|后端|开发|工程师/i.test(name)
          ? "技术负责人/架构负责人"
          : name.includes("算法") || /ai|机器学习|深度学习/i.test(name)
          ? "算法负责人/算法总监"
          : name.includes("产品")
          ? "产品总监/业务负责人"
          : "团队负责人/业务负责人";
      const chain = [name, stage1, stage2];
      return [
        {
          career: stage1,
          weight: 72,
          reason: "template-fallback",
          chain,
          hopCount: 2,
          explain: `【模板兜底】${chain.join(" -> ")}。当图谱缺少 NEXT_ROLE 边时，用于展示“多段晋升路径”；建议后续补齐真实边替换。`,
          sampleJobs: []
        },
        {
          career: stage2,
          weight: 68,
          reason: "template-fallback",
          chain,
          hopCount: 2,
          explain: `【模板兜底】${chain.join(" -> ")}。当图谱缺少 NEXT_ROLE 边时，用于展示“多段晋升路径”；建议后续补齐真实边替换。`,
          sampleJobs: []
        }
      ];
    };
    const buildTemplateSwitching = (career) => {
      const name = String(career || "").trim() || "目标职业";
      const lower = name.toLowerCase();
      const picks =
        name.includes("算法") || name.includes("机器学习") || name.includes("深度学习") || lower.includes("ai") || lower.includes("ml")
          ? ["数据科学家", "推荐系统工程师", "NLP/LLM应用工程师"]
          : name.includes("前端")
          ? ["全栈开发工程师", "低代码平台工程师", "产品技术顾问"]
          : name.includes("后端")
          ? ["平台开发工程师", "数据工程师", "云原生工程师"]
          : name.includes("测试") || lower.includes("qa")
          ? ["自动化测试工程师", "测试开发工程师", "质量平台工程师"]
          : name.includes("产品")
          ? ["项目经理", "运营增长", "数据分析师"]
          : ["产品经理", "项目经理", "数据分析师"];
      return picks.slice(0, 3).map((to, idx) => {
        const chain = [name, "过渡岗位", to];
        const w = 70 - idx * 4;
        return {
          career: to,
          weight: w,
          reason: "template-fallback",
          chain,
          hopCount: 2,
          explain: `【模板兜底】${chain.join(" -> ")}。当图谱缺少 CAN_SWITCH_TO 边时，用于展示“多段换岗路径”；建议后续补齐真实边替换。`,
          sampleJobs: []
        };
      });
    };
    const normalizeCareerName = (name) =>
      String(name || '')
        .toLowerCase()
        .replace(/（.*?）|\(.*?\)|【.*?】|\[.*?\]/g, '')
        .replace(/[-_/|].*$/, '')
        .replace(/工程师|专员|顾问|助理|经理|主管|总监|总经理|高级|中级|初级|资深|岗位|方向/g, '')
        .replace(/\s+/g, '')
        .trim();
    const scoreCareerName = (queryName, candidateName) => {
      const q = normalizeCareerName(queryName);
      const c = normalizeCareerName(candidateName);
      if (!q || !c) return 0;
      if (q === c) return 100;
      let score = 0;
      if (c.includes(q) || q.includes(c)) score += 70;
      const chars = new Set(q.split(''));
      for (const ch of chars) {
        if (c.includes(ch)) score += 3;
      }
      return score;
    };
    const careerName = String(req.query.careerName || '').trim();
    if (!careerName) return res.status(400).json({ code: -1, msg: 'careerName不能为空' });
    // 题目要求：至少展示 10 个岗位样例（岗位画像）
    // 若前端传入较小 jobLimit，这里也做向上兜底；同时当中心职业 ALIGNS_WITH 数据不足时，会用 NEXT_ROLE/CAN_SWITCH_TO 关联职业补齐。
    const jobLimit = Math.min(20, Math.max(10, toNumberSafe(req.query.jobLimit) || 12));

    session = neo4jDriver.session({ defaultAccessMode: neo4j.session.READ });
    const resolved = await session.run(
      `MATCH (c:Career)
       WHERE toLower(coalesce(c.name, '')) = toLower($name)
          OR toLower(coalesce(c.displayName, '')) = toLower($name)
       RETURN c.name AS name
       LIMIT 1`,
      { name: careerName }
    );
    const canonical = resolved.records[0]?.get('name') || careerName;
    let finalCareer = canonical;
    if (canonical === careerName) {
      const stripped = String(careerName)
        .replace(/（.*?）|\(.*?\)|【.*?】|\[.*?\]/g, '')
        .replace(/[-_/|].*$/, '')
        .trim();
      if (stripped && stripped !== careerName) {
        const strippedRes = await session.run(
          `MATCH (c:Career)
           WHERE toLower(coalesce(c.name, '')) = toLower($name)
              OR toLower(coalesce(c.displayName, '')) = toLower($name)
           RETURN c.name AS name
           LIMIT 1`,
          { name: stripped }
        );
        if (strippedRes.records.length) finalCareer = strippedRes.records[0].get('name');
      }
      const fuzzy = await session.run(
        `MATCH (c:Career)
         WHERE toLower(coalesce(c.name, '')) CONTAINS toLower($name)
            OR toLower($name) CONTAINS toLower(coalesce(c.name, ''))
         RETURN c.name AS name
         LIMIT 1`,
        { name: careerName }
      );
      if (fuzzy.records.length) finalCareer = fuzzy.records[0].get('name');
    }
    // 若仍未命中到有岗位映射的职业，尝试从“已有 ALIGNS_WITH 的职业”中做相似名回退
    const alignCheck = await session.run(
      `MATCH (:Career {name: $name})-[r:ALIGNS_WITH]->(:Job)
       RETURN count(r) AS alignCount`,
      { name: finalCareer }
    );
    const currentAlign = toNumberSafe(alignCheck.records[0]?.get('alignCount'));
    if (currentAlign === 0) {
      const candidateRes = await session.run(
        `MATCH (c:Career)-[:ALIGNS_WITH]->(:Job)
         RETURN DISTINCT c.name AS name`
      );
      let best = null;
      for (const rec of candidateRes.records) {
        const candidate = rec.get('name');
        const s = scoreCareerName(careerName, candidate);
        if (!best || s > best.score) best = { name: candidate, score: s };
      }
      if (best && best.score >= 42) {
        finalCareer = best.name;
      }
    }

    const jobsRes = await session.run(
      `MATCH (c:Career {name: $name})-[r:ALIGNS_WITH]->(j:Job)
       OPTIONAL MATCH (j)-[:IN_CITY]->(city:City)
       OPTIONAL MATCH (j)-[:REQUIRES_SKILL]->(st:SkillTag)
       OPTIONAL MATCH (j)-[:REQUIRES_CERTIFICATE]->(cert:Certificate)
       OPTIONAL MATCH (j)-[:REQUIRES_QUALITY]->(q:Quality)
       WITH j, r, city,
            collect(DISTINCT st.name) AS skillList,
            collect(DISTINCT cert.name) AS certList,
            collect(DISTINCT q.name) AS qualityList
       OPTIONAL MATCH (j)-[:REQUIRES_INTERNSHIP_PROFILE]->(ip:InternshipRequirement)
       WITH j, r, city, skillList, certList, qualityList, collect(DISTINCT ip.name) AS ipList
       OPTIONAL MATCH (j)-[:OFFERS_SALARY]->(sal:SalaryRange)
       WITH j, r, city, skillList, certList, qualityList, ipList, collect(DISTINCT sal.name) AS salList
       RETURN j.name AS jobName,
              coalesce(j.code, '') AS jobCode,
              coalesce(city.name, '') AS city,
              coalesce(j.company, '') AS company,
              coalesce(j.salary, head(salList), '') AS salary,
              coalesce(r.score, 0) AS score,
              coalesce(j.description, '') AS description,
              [x IN skillList WHERE x IS NOT NULL] AS skills,
              [x IN certList WHERE x IS NOT NULL] AS certificates,
              [x IN qualityList WHERE x IS NOT NULL] AS qualities,
              [x IN ipList WHERE x IS NOT NULL] AS internshipProfiles
       ORDER BY score DESC, jobName
       LIMIT $jobLimit`,
      { name: finalCareer, jobLimit: neo4j.int(jobLimit) }
    );
    const statRes = await session.run(
      `MATCH (c:Career {name: $name})
       WITH count(c) AS careerCount
       MATCH (j:Job)
       WITH careerCount, count(j) AS jobCount
       OPTIONAL MATCH (:Career {name: $name})-[r:ALIGNS_WITH]->(:Job)
       WITH careerCount, jobCount, count(r) AS alignCount
       OPTIONAL MATCH (:Career {name: $name})-[:NEXT_ROLE]->(:Career)
       WITH careerCount, jobCount, alignCount, count(*) AS nextCount
       OPTIONAL MATCH (:Career {name: $name})-[:CAN_SWITCH_TO]->(:Career)
       RETURN careerCount, jobCount, alignCount, nextCount, count(*) AS switchCount`,
      { name: finalCareer }
    );
    // 多跳血缘路径：垂直晋升/换岗尽量展示“职业链路”而非仅单跳方向
    const nextRes = await session.run(
      `MATCH p=(c:Career {name: $name})-[:NEXT_ROLE*1..3]->(n:Career)
       WITH n, p, relationships(p) AS rels, nodes(p) AS ns
       WITH n,
            reduce(sumW=0.0, r IN rels | sumW + toFloat(coalesce(r.weight, 70))) AS sumW,
            toFloat(size(rels)) AS relCount,
            coalesce(last(rels).reason, '') AS reason,
            [x IN ns | x.name] AS chain
       RETURN n.name AS career,
              toInteger(round(sumW / relCount)) AS weight,
              reason,
              chain
       ORDER BY weight DESC, career
       LIMIT 24`,
      { name: finalCareer }
    );
    const switchRes = await session.run(
      `MATCH p=(c:Career {name: $name})-[:CAN_SWITCH_TO*1..3]->(n:Career)
       WITH n, p, relationships(p) AS rels, nodes(p) AS ns
       WITH n,
            reduce(sumW=0.0, r IN rels | sumW + toFloat(coalesce(r.weight, 65))) AS sumW,
            toFloat(size(rels)) AS relCount,
            coalesce(last(rels).reason, '') AS reason,
            [x IN ns | x.name] AS chain
       RETURN n.name AS career,
              toInteger(round(sumW / relCount)) AS weight,
              reason,
              chain
       ORDER BY weight DESC, career
       LIMIT 24`,
      { name: finalCareer }
    );

    const jobsRaw = jobsRes.records.map((r) => {
      const skills = r.get('skills');
      const certs = r.get('certificates');
      const quals = r.get('qualities');
      const ips = r.get('internshipProfiles');
      return {
        jobName: r.get('jobName'),
        jobCode: r.get('jobCode'),
        city: r.get('city'),
        company: r.get('company'),
        salary: r.get('salary'),
        score: toNumberSafe(r.get('score')),
        descriptionPreview: String(r.get('description') || '').replace(/\s+/g, ' ').slice(0, 160),
        description: String(r.get('description') || ''),
        skills: Array.isArray(skills) ? skills.filter(Boolean) : [],
        certificates: Array.isArray(certs) ? certs.filter(Boolean) : [],
        qualities: Array.isArray(quals) ? quals.filter(Boolean) : [],
        internshipProfiles: Array.isArray(ips) ? ips.filter(Boolean) : []
      };
    });
    // 去重：以 jobCode 为主键；无 code 时才退化到 jobName+company+city，避免误删同名不同公司的岗位
    const jobsMap = new Map();
    for (const j of jobsRaw) {
      const key =
        String(j.jobCode || '').trim() ||
        `${String(j.jobName || '').trim()}|${String(j.company || '').trim()}|${String(j.city || '').trim()}`;
      if (!key) continue;
      const prev = jobsMap.get(key);
      if (!prev || Number(j.score || 0) > Number(prev.score || 0)) {
        jobsMap.set(key, j);
      }
    }
    let jobs = Array.from(jobsMap.values())
      .sort((a, b) => Number(b.score || 0) - Number(a.score || 0))
      .slice(0, jobLimit);
    const progressionMap = new Map();
    for (const r of nextRes.records) {
      const to = r.get('career');
      if (!to) continue;
      const wt = toNumberSafe(r.get('weight'));
      const rs = r.get('reason') || 'vertical-growth';
      const chain = r.get('chain') || [finalCareer, to];
      const prev = progressionMap.get(to);
      if (!prev || wt > prev.weight) {
        progressionMap.set(to, { career: to, weight: wt, reason: rs, chain });
      }
    }
    const progression = Array.from(progressionMap.values())
      .sort((a, b) => Number(b.weight || 0) - Number(a.weight || 0))
      .slice(0, 12)
      .map((p) => ({
        career: p.career,
        weight: p.weight,
        reason: p.reason,
        chain: Array.isArray(p.chain) ? p.chain : [finalCareer, p.career],
        hopCount: Array.isArray(p.chain) ? Math.max(1, p.chain.length - 1) : 1,
        explain: buildCareerPathExplain(finalCareer, p.career, p.weight, p.reason, 'vertical', p.chain)
      }));

    const switchingMap = new Map();
    for (const r of switchRes.records) {
      const to = r.get('career');
      if (!to) continue;
      const wt = toNumberSafe(r.get('weight'));
      const rs = r.get('reason') || 'skill-overlap-transfer';
      const chain = r.get('chain') || [finalCareer, to];
      const prev = switchingMap.get(to);
      if (!prev || wt > prev.weight) {
        switchingMap.set(to, { career: to, weight: wt, reason: rs, chain });
      }
    }
    const switching = Array.from(switchingMap.values())
      .sort((a, b) => Number(b.weight || 0) - Number(a.weight || 0))
      .slice(0, 12)
      .map((s) => ({
        career: s.career,
        weight: s.weight,
        reason: s.reason,
        chain: Array.isArray(s.chain) ? s.chain : [finalCareer, s.career],
        hopCount: Array.isArray(s.chain) ? Math.max(1, s.chain.length - 1) : 1,
        explain: buildCareerPathExplain(finalCareer, s.career, s.weight, s.reason, 'switch', s.chain)
      }));

    // 兜底：当图谱缺少 NEXT_ROLE / CAN_SWITCH_TO 边时，仍需输出“多段路径”以支撑报告导出
    const progressionFinal = progression.length ? progression : buildTemplateVertical(finalCareer);
    const switchingFinal = switching.length ? switching : buildTemplateSwitching(finalCareer);

    const targetNames = [
      ...new Set([
        ...progressionFinal.map((p) => p.career).filter(Boolean),
        ...switchingFinal.map((s) => s.career).filter(Boolean)
      ])
    ];

    // 如果中心职业岗位样例不足 10 个，则从相关“晋升/换岗目标职业”的 ALIGNS_WITH 中继续补齐。
    if (targetNames.length && jobsMap.size < jobLimit) {
      const need = jobLimit - jobsMap.size;
      const extraLimit = neo4j.int(Math.min(80, need * 4));
      const extraRes = await session.run(
        `MATCH (c:Career)-[r:ALIGNS_WITH]->(j:Job)
         WHERE c.name IN $careerNames
         OPTIONAL MATCH (j)-[:IN_CITY]->(city:City)
         OPTIONAL MATCH (j)-[:REQUIRES_SKILL]->(st:SkillTag)
         OPTIONAL MATCH (j)-[:REQUIRES_CERTIFICATE]->(cert:Certificate)
         OPTIONAL MATCH (j)-[:REQUIRES_QUALITY]->(q:Quality)
         OPTIONAL MATCH (j)-[:REQUIRES_INTERNSHIP_PROFILE]->(ip:InternshipRequirement)
         OPTIONAL MATCH (j)-[:OFFERS_SALARY]->(sal:SalaryRange)
         WITH j, city,
              collect(DISTINCT st.name) AS skillList,
              collect(DISTINCT cert.name) AS certList,
              collect(DISTINCT q.name) AS qualityList,
              collect(DISTINCT ip.name) AS ipList,
              collect(DISTINCT sal.name) AS salList,
              max(coalesce(r.score, 0)) AS score
         RETURN j.name AS jobName,
                coalesce(j.code, '') AS jobCode,
                coalesce(j.company, '') AS company,
                coalesce(city.name, '') AS city,
                coalesce(j.salary, head(salList), '') AS salary,
                score,
                coalesce(j.description, '') AS description,
                [x IN skillList WHERE x IS NOT NULL] AS skills,
                [x IN certList WHERE x IS NOT NULL] AS certificates,
                [x IN qualityList WHERE x IS NOT NULL] AS qualities,
                [x IN ipList WHERE x IS NOT NULL] AS internshipProfiles
         ORDER BY score DESC, jobName
         LIMIT $limit`,
        { careerNames: targetNames, limit: extraLimit }
      );

      const extraRaw = extraRes.records.map((r) => {
        const skills = r.get('skills');
        const certs = r.get('certificates');
        const quals = r.get('qualities');
        const ips = r.get('internshipProfiles');
        return {
          jobName: r.get('jobName'),
          jobCode: r.get('jobCode'),
          city: r.get('city'),
          company: r.get('company'),
          salary: r.get('salary'),
          score: toNumberSafe(r.get('score')),
          descriptionPreview: String(r.get('description') || '').replace(/\s+/g, ' ').slice(0, 160),
          description: String(r.get('description') || ''),
          skills: Array.isArray(skills) ? skills.filter(Boolean) : [],
          certificates: Array.isArray(certs) ? certs.filter(Boolean) : [],
          qualities: Array.isArray(quals) ? quals.filter(Boolean) : [],
          internshipProfiles: Array.isArray(ips) ? ips.filter(Boolean) : []
        };
      });

      for (const j of extraRaw) {
        const key =
          String(j.jobCode || '').trim() ||
          `${String(j.jobName || '').trim()}|${String(j.company || '').trim()}|${String(j.city || '').trim()}`;
        if (!key) continue;
        const prev = jobsMap.get(key);
        if (!prev || Number(j.score || 0) > Number(prev.score || 0)) {
          jobsMap.set(key, j);
        }
      }

      jobs = Array.from(jobsMap.values())
        .sort((a, b) => Number(b.score || 0) - Number(a.score || 0))
        .slice(0, jobLimit);
    }
    const samplesByCareer = {};
    if (targetNames.length) {
      const sampRes = await session.run(
        `UNWIND $targets AS tname
         MATCH (c:Career {name: tname})-[r:ALIGNS_WITH]->(j:Job)
         OPTIONAL MATCH (j)-[:IN_CITY]->(cy:City)
         WITH tname, j, coalesce(r.score, 0) AS sc, coalesce(cy.name, '') AS cty
         ORDER BY sc DESC
         WITH tname, collect({ jobName: j.name, jobCode: coalesce(j.code, ''), city: cty, score: sc })[0..3] AS samples
         RETURN tname AS career, samples`,
        { targets: targetNames }
      );
      for (const rec of sampRes.records) {
        const cname = rec.get('career');
        const raw = rec.get('samples') || [];
        samplesByCareer[cname] = raw
          .filter((s) => s && String(s.jobCode || '').trim())
          .map((s) => ({
            jobName: s.jobName,
            jobCode: String(s.jobCode || ''),
            city: s.city || '',
            score: toNumberSafe(s.score)
          }));
      }
    }
    progressionFinal.forEach((p) => {
      p.sampleJobs = samplesByCareer[p.career] || p.sampleJobs || [];
    });
    switchingFinal.forEach((s) => {
      s.sampleJobs = samplesByCareer[s.career] || s.sampleJobs || [];
    });
    const statRow = statRes.records[0];
    const graphStats = statRow
      ? {
          careerCount: toNumberSafe(statRow.get("careerCount")),
          // 以最终返回给前端的岗位数为准（可能包含补齐的岗位样例）
          jobCount: jobs.length,
          alignCount: toNumberSafe(statRow.get("alignCount")),
          nextCount: toNumberSafe(statRow.get("nextCount")),
          switchCount: toNumberSafe(statRow.get("switchCount")),
        }
      : { careerCount: 0, jobCount: 0, alignCount: 0, nextCount: 0, switchCount: 0 };
    const mappingStatus =
      graphStats.careerCount === 0
        ? "career_not_found"
        : graphStats.jobCount === 0
        ? "job_graph_empty"
        : graphStats.alignCount === 0
        ? "career_job_not_aligned"
        : "ok";
    const mappingHint =
      mappingStatus === "ok"
        ? "职业与岗位映射正常，可展示岗位样例。"
        : mappingStatus === "career_not_found"
        ? `未找到职业节点「${finalCareer}」，请检查 Career 名称与前端 career_name 是否一致。`
        : mappingStatus === "job_graph_empty"
        ? "当前库内没有 Job 节点，请先执行 JD 导入（build:jd22:kg）。"
        : "职业存在但无 ALIGNS_WITH 边，请执行 bridge:kg 与 sync:career。";

    return res.json({
      code: 0,
      data: {
        careerName: finalCareer,
        jobs,
        progression: progressionFinal,
        switching: switchingFinal,
        mappingStatus,
        mappingHint,
        graphStats
      }
    });
  } catch (error) {
    return res.status(500).json({ code: -1, msg: error.message });
  } finally {
    if (session) await session.close();
  }
});

/** 单岗位完整画像（供前端 Job 详情抽屉） */
app.get('/api/career/job-detail', async (req, res) => {
  let session = null;
  try {
    const jobCode = String(req.query.jobCode || '').trim();
    if (!jobCode) return res.status(400).json({ code: -1, msg: 'jobCode不能为空' });

    session = neo4jDriver.session({ defaultAccessMode: neo4j.session.READ });
    const r = await session.run(
      `MATCH (j:Job {code: $code})
       OPTIONAL MATCH (j)-[:IN_CITY]->(city:City)
       OPTIONAL MATCH (j)-[:BELONGS_TO]->(cat:JobCategory)
       OPTIONAL MATCH (j)-[:REQUIRES_SKILL]->(s:SkillTag)
       WITH j, city, cat, collect(DISTINCT s.name) AS skillList
       OPTIONAL MATCH (j)-[:REQUIRES_QUALITY]->(q:Quality)
       WITH j, city, cat, skillList, collect(DISTINCT q.name) AS qualityList
       OPTIONAL MATCH (j)-[:REQUIRES_CERTIFICATE]->(cert:Certificate)
       WITH j, city, cat, skillList, qualityList, collect(DISTINCT cert.name) AS certList
       OPTIONAL MATCH (j)-[:REQUIRES_INTERNSHIP_PROFILE]->(ip:InternshipRequirement)
       WITH j, city, cat, skillList, qualityList, certList, collect(DISTINCT ip.name) AS ipList
       OPTIONAL MATCH (j)-[:REQUIRES_EDUCATION]->(edu:Education)
       OPTIONAL MATCH (j)-[:REQUIRES_EXPERIENCE]->(ex:Experience)
       OPTIONAL MATCH (j)-[:OFFERS_SALARY]->(sal:SalaryRange)
       WITH j, city, cat, skillList, qualityList, certList, ipList,
            head(collect(DISTINCT edu.name)) AS education,
            head(collect(DISTINCT ex.name)) AS experience,
            head(collect(DISTINCT sal.name)) AS salaryRange
       RETURN coalesce(j.name, '') AS jobName,
              coalesce(j.code, '') AS jobCode,
              coalesce(j.company, '') AS company,
              coalesce(j.industry, '') AS industry,
              coalesce(j.sourceUrl, '') AS sourceUrl,
              coalesce(j.description, '') AS description,
              coalesce(city.name, '') AS city,
              coalesce(cat.name, '') AS jobCategory,
              coalesce(education, '') AS education,
              coalesce(experience, '') AS experience,
              coalesce(j.salary, salaryRange, '') AS salary,
              [x IN skillList WHERE x IS NOT NULL] AS skills,
              [x IN qualityList WHERE x IS NOT NULL] AS qualities,
              [x IN certList WHERE x IS NOT NULL] AS certificates,
              [x IN ipList WHERE x IS NOT NULL] AS internshipProfiles`,
      { code: jobCode }
    );
    if (!r.records.length) {
      return res.status(404).json({ code: -1, msg: '未找到该岗位编码' });
    }
    const row = r.records[0];
    return res.json({
      code: 0,
      data: {
        jobName: row.get('jobName'),
        jobCode: row.get('jobCode'),
        company: row.get('company'),
        industry: row.get('industry'),
        sourceUrl: row.get('sourceUrl'),
        description: row.get('description'),
        city: row.get('city'),
        jobCategory: row.get('jobCategory'),
        education: row.get('education'),
        experience: row.get('experience'),
        salary: row.get('salary'),
        skills: row.get('skills') || [],
        qualities: row.get('qualities') || [],
        certificates: row.get('certificates') || [],
        internshipProfiles: row.get('internshipProfiles') || []
      }
    });
  } catch (error) {
    return res.status(500).json({ code: -1, msg: error.message });
  } finally {
    if (session) await session.close();
  }
});

// 首页
app.get("/", (req, res) => {
  res.json({
    message: `🚀 AI服务运行中（${AI_PROVIDER === "zhipu" ? "智普 glm-4" : "DeepSeek"}）`,
    endpoints: [
      "POST /api/assessment/init - 初始化AI测评",
      "POST /api/assessment/submit-answer - 提交测评答案",
      "POST /api/assessment/generate-report - 生成测评报告",
      "POST /api/interview/init - 初始化AI面试",
      "POST /api/interview/submit-answer - 提交面试回答",
      "POST /api/interview/generate-report - 生成面试报告",
      "POST /api/portrait/init-with-resume - PDF简历+个人信息生成初步画像",
      "POST /api/portrait/fuse-final - 初步画像与深度画像融合",
      "POST /api/portrait/interview-feedback - 面试结果回写Neo4j用户子图"
    ]
  });
});

// 混合检索（向量 + BM25 + 图谱召回），供前端"智能职业搜索"使用
app.get("/api/search/hybrid", async (req, res) => {
  try {
    const q = String(req.query.q || req.query.query || "").trim();
    if (!q) return res.status(400).json({ code: -1, msg: "缺少查询参数 q" });
    const topK = Math.min(Number(req.query.k || 10), 50);
    const { hybridSearch } = require("./vector/hybrid");
    const results = await hybridSearch(q, topK, { useGraph: true });
    res.json({ code: 0, data: results });
  } catch (e) {
    res.status(500).json({ code: -1, msg: "混合检索失败: " + e.message });
  }
});

const PORT = process.env.PORT || 3000;
app.listen(PORT, () => {
  console.log(`✅ 服务器启动: http://localhost:${PORT}`);
  console.log(`🤖 AI 提供商: ${AI_PROVIDER}${AI_PROVIDER === "zhipu" ? " (glm-4)" : " (deepseek-chat)"}`);
});