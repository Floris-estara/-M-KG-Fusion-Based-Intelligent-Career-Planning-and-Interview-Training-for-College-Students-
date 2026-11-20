const fs = require("fs");
const path = require("path");
const mysql = require("mysql2/promise");

const DB_CONFIG = {
  host: process.env.MYSQL_HOST || "YOUR-DB-HOST",
  port: Number(process.env.MYSQL_PORT || 43306),
  user: process.env.MYSQL_USER || "202312010708",
  password: process.env.MYSQL_PASSWORD || "",
  database: process.env.MYSQL_DATABASE || "coursedesign202312010708",
};

const CSV_DIR = path.join(process.cwd(), "岗位画像分析结果报告");

const CAPABILITY_CLUSTER_EXPLANATION =
  "本表采用「能力标签聚类」而非「招聘网站岗位名称一一对应」：先从 JD 样本中抽取与产品、沟通、创新、学习、抗压等相关的通用能力句段，再映射到目标岗位；因此证据来源 CSV 可能与岗位名称不完全一致（例如从 BD、销售、运营类 JD 中抽取产品/沟通能力证据），属于设计上的跨岗能力聚合，不是数据错配。";

const TARGET_CAREERS = [
  "前端开发工程师",
  "后端开发工程师",
  "全栈开发工程师",
  "数据分析师",
  "AI工程师",
  "UI/UX设计师",
  "产品经理",
  "测试工程师",
  "运维工程师",
  "网络安全工程师",
];

const CAREER_ALIASES = {
  "前端开发工程师": ["前端开发", "web前端", "前端工程师"],
  "后端开发工程师": ["后端开发", "java", "c/c++", "c++", "后端工程师"],
  "全栈开发工程师": ["全栈", "fullstack"],
  "数据分析师": ["数据分析", "bi", "商业分析"],
  "AI工程师": ["ai", "算法", "人工智能", "机器学习", "科研人员"],
  "UI/UX设计师": ["ui", "ux", "交互设计", "视觉设计", "内容审核"],
  "产品经理": ["产品经理", "产品", "bd经理", "大客户代表", "网络销售", "网络客服"],
  "测试工程师": ["测试工程师", "软件测试", "硬件测试", "质量管理_测试"],
  "运维工程师": ["运维", "实施工程师", "技术支持工程师"],
  "网络安全工程师": ["网络安全", "安全工程师"],
};

/** 无独立 *_岗位数据.csv 时：从下列文件合并或按关键词筛行，补全证据（能力标签聚类，非岗位名一一对应） */
const EVIDENCE_MERGE_CONFIG = {
  "全栈开发工程师": {
    strategy: "merge_files",
    files: ["前端开发_岗位数据.csv", "Java_岗位数据.csv", "C_C++_岗位数据.csv"],
    note: "合并前端与后端开发 JD 样本，覆盖全栈所需前后端能力证据",
  },
  "数据分析师": {
    strategy: "filter_rows",
    files: ["Java_岗位数据.csv", "科研人员_岗位数据.csv", "测试工程师_岗位数据.csv"],
    rowFilter: "data_analyst",
    fallbackMergeFiles: ["Java_岗位数据.csv"],
    note: "从开发/科研/测试类 JD 中筛选含数据分析、SQL、统计等关键词的任职要求句段",
  },
  "网络安全工程师": {
    strategy: "filter_rows",
    files: ["Java_岗位数据.csv", "测试工程师_岗位数据.csv", "技术支持工程师_岗位数据.csv"],
    rowFilter: "security",
    fallbackMergeFiles: ["测试工程师_岗位数据.csv", "技术支持工程师_岗位数据.csv"],
    note: "从开发/测试/技术支持 JD 中筛选含安全、渗透、漏洞等等关键词的任职要求句段",
  },
};

const COMPANY_INTRO_PATTERNS = [
  /成立于|公司(?:简介|介绍)|股票代码|深交所|港交所|致力于|主营业务|注册资金|是一家|集团(?:成立|总部)|里程碑|荣誉|资质认证/,
  /研究组简介|依托于.*实验室|洁净能源国家实验室/,
];

const REQUIREMENT_HINT_PATTERNS = [
  /任职(?:要求|条件|资格)|岗位(?:要求|职责)|职责描述|任职要求|岗位要求|技能要求|优先|熟悉|掌握|负责|经验/,
];

function rowTextMatchesFilter(rawText, filterName) {
  const t = String(rawText || "");
  if (filterName === "data_analyst") {
    return /数据分析|数据挖掘|数据仓库|数仓|报表|可视化|SQL|Python|统计|建模|BI|Tableau|Power\s*BI|Excel|业务数据/i.test(t);
  }
  if (filterName === "security") {
    return /网络安全|信息安全|渗透|漏洞|攻防|等保|防火墙|安全加固|应急响应|密码|逆向|Web\s*安全|安全工程师|漏洞扫描|安全审计|攻防演练/i.test(t);
  }
  return true;
}

function isLikelyCompanyIntro(s) {
  const x = String(s || "").trim();
  if (x.length < 20) return false;
  if (/任职|岗位|职责|要求|优先|熟悉|掌握|负责|经验|学历|专业/.test(x) && x.length < 220) return false;
  if (x.length > 180 && !REQUIREMENT_HINT_PATTERNS.some((re) => re.test(x))) return true;
  return COMPANY_INTRO_PATTERNS.some((re) => re.test(x));
}

const SECURITY_EVIDENCE_RE =
  /网络安全|信息安全|网络\s*安全|渗透|漏洞|攻防|等保|防火墙|加密|应急响应|审计|漏洞扫描|攻防演练|恶意|入侵|密码学|Web\s*安全|数据安全|安全审计|安全合规|VASP|牌照/;

function sentenceScore(s, careerName) {
  let score = 0;
  const x = String(s || "").trim();
  if (!x || x.length < 8) return -100;
  if (isLikelyCompanyIntro(x)) score -= 80;
  if (x.length > 160) score -= 30;
  if (x.length > 120) score -= 15;
  if (REQUIREMENT_HINT_PATTERNS.some((re) => re.test(x))) score += 40;
  if (/^\d+[、.]/.test(x)) score += 5;
  if (/优先|熟练|掌握|熟悉|负责/.test(x)) score += 15;
  if (careerName === "AI工程师" && /传热|工程热力学|流体力学|应急管理|北斗(?!.*算法)/.test(x) && !/任职|任职要求|岗位职责/.test(x)) {
    score -= 70;
  }
  if (careerName === "网络安全工程师" && !SECURITY_EVIDENCE_RE.test(x)) {
    score -= 35;
  }
  return score;
}

function trimEvidence(s, maxLen = 100) {
  const t = String(s || "").replace(/\s+/g, " ").replace(/\|/g, "／").trim();
  if (t.length <= maxLen) return t;
  return `${t.slice(0, maxLen).replace(/[，,；;、]$/, "")}…`;
}

function pickRefinedEvidence(texts, keywords, maxPieces = 2, careerName, relaxedSecurity = false, usedGlobal = null) {
  const candidates = [];
  for (const t of texts) {
    const parts = splitByPunc(stripHtml(t));
    for (const p of parts) {
      if (!keywords.some((kw) => p.includes(kw))) continue;
      if (isLikelyCompanyIntro(p)) continue;
      if (careerName === "网络安全工程师" && !relaxedSecurity && !SECURITY_EVIDENCE_RE.test(p)) continue;
      const trimmed = trimEvidence(p, 95);
      const gkey = trimmed.slice(0, 36);
      if (usedGlobal && usedGlobal.has(gkey)) continue;
      candidates.push({ p, sc: sentenceScore(p, careerName) });
    }
  }
  candidates.sort((a, b) => b.sc - a.sc);
  const out = [];
  const seen = new Set();
  for (const { p } of candidates) {
    const key = p.slice(0, 40);
    if (seen.has(key)) continue;
    seen.add(key);
    const trimmed = trimEvidence(p, 95);
    const gkey = trimmed.slice(0, 36);
    if (usedGlobal && usedGlobal.has(gkey)) continue;
    if (usedGlobal) usedGlobal.add(gkey);
    out.push(trimmed);
    if (out.length >= maxPieces) break;
  }
  if (out.length >= 2 && out[0].slice(0, 17) === out[1].slice(0, 17)) out.pop();
  return out;
}

function filterTextsForQualityEvidence(texts, careerName) {
  if (careerName === "网络安全工程师") {
    const sec = texts.filter((t) => rowTextMatchesFilter(t, "security"));
    return sec.length >= 5 ? sec : texts;
  }
  if (careerName === "数据分析师") {
    const d = texts.filter((t) => rowTextMatchesFilter(t, "data_analyst"));
    return d.length >= 5 ? d : texts;
  }
  if (careerName === "AI工程师") {
    const a = texts.filter((t) =>
      /Python|机器学习|深度学习|算法|人工智能|神经网络|模型|研发|论文|科研|视觉|NLP/.test(t)
    );
    return a.length >= 5 ? a : texts;
  }
  return texts;
}

const CERT_KEYWORDS = [
  "pmp", "npdp", "cda", "cdoa", "cisp", "cissp", "iso27001",
  "istqb", "adobe", "软考", "计算机二级", "华为认证", "阿里云", "腾讯云", "aws", "rhce", "cka",
];

const MAJOR_KEYWORDS = [
  "计算机", "软件工程", "信息安全", "网络工程", "数据科学", "统计", "数学", "工业设计", "视觉传达",
  "交互设计", "电子信息", "自动化", "市场营销", "管理",
];

const QUALITY_RULES = {
  innovation: { label: "创新", kws: ["创新", "优化", "改进", "创意", "方案设计", "迭代优化", "用户体验"] },
  learning: { label: "学习", kws: ["学习", "自驱", "成长", "钻研", "快速上手", "掌握新技术"] },
  pressure: { label: "抗压", kws: ["抗压", "高强度", "deadline", "加班", "应急", "稳定交付"] },
  communication: { label: "沟通", kws: ["沟通", "协作", "跨部门", "表达", "团队合作", "对接"] },
};

function normalize(s) {
  return String(s || "").toLowerCase().trim();
}

function stripHtml(s) {
  return String(s || "").replace(/<br\s*\/?>/gi, " ").replace(/<[^>]+>/g, " ").replace(/\s+/g, " ").trim();
}

function dedup(arr) {
  return [...new Set((arr || []).filter(Boolean))];
}

function splitByPunc(text) {
  return String(text || "").split(/[；;。.!！？\n\r]/).map((x) => x.trim()).filter(Boolean);
}

function inferCareerFromFileName(fileName) {
  const base = path.basename(fileName, path.extname(fileName)).replace(/_岗位数据$/, "");
  const n = normalize(base);
  for (const career of TARGET_CAREERS) {
    if (normalize(career).includes(n) || n.includes(normalize(career))) return career;
    const aliases = CAREER_ALIASES[career] || [];
    if (aliases.some((a) => n.includes(normalize(a)))) return career;
  }
  return null;
}

function inferEducation(texts) {
  const levels = ["博士", "硕士", "本科", "大专"];
  const count = new Map(levels.map((x) => [x, 0]));
  for (const t of texts) {
    for (const lv of levels) if (t.includes(lv)) count.set(lv, count.get(lv) + 1);
  }
  const sorted = [...count.entries()].sort((a, b) => b[1] - a[1]);
  return sorted[0][1] > 0 ? `${sorted[0][0]}及以上` : null;
}

function inferExperience(texts) {
  const hit = new Map();
  for (const t of texts) {
    const m = t.match(/(\d)\s*[-~至]\s*(\d)\s*年/);
    if (m) {
      const k = `${m[1]}-${m[2]}年`;
      hit.set(k, (hit.get(k) || 0) + 1);
      continue;
    }
    const n = t.match(/(\d)\s*年.*经验|经验.*(\d)\s*年/);
    if (n) {
      const y = n[1] || n[2];
      const k = `${y}+年`;
      hit.set(k, (hit.get(k) || 0) + 1);
    }
  }
  if (!hit.size) return null;
  return [...hit.entries()].sort((a, b) => b[1] - a[1])[0][0];
}

function inferMajors(texts) {
  const map = new Map();
  for (const t of texts) {
    for (const k of MAJOR_KEYWORDS) {
      if (t.includes(k)) map.set(k, (map.get(k) || 0) + 1);
    }
  }
  return map.size ? [...map.entries()].sort((a, b) => b[1] - a[1]).slice(0, 3).map(([k]) => k) : [];
}

function inferCerts(texts, careerName) {
  const map = new Map();
  const isDesign = String(careerName || "").includes("UI") || String(careerName || "").includes("设计");
  for (const raw of texts) {
    const t = normalize(raw);
    for (const k of CERT_KEYWORDS) {
      if (!isDesign && normalize(k) === "adobe") continue;
      if (t.includes(normalize(k))) map.set(k.toUpperCase(), (map.get(k.toUpperCase()) || 0) + 1);
    }
  }
  const ranked = map.size ? [...map.entries()].sort((a, b) => b[1] - a[1]).map(([k]) => k) : [];
  let list = ranked.slice(0, 5);
  if (careerName === "数据分析师") {
    const denied = /^(CKA|AWS|RHCE|PMP)$/i;
    const ok = ranked.filter((c) => !denied.test(String(c)));
    list = ok.slice(0, 5);
  }
  return list;
}

function inferInternship(texts, sampleCount) {
  const total = Math.max(sampleCount, 1);
  let hit = 0;
  for (const t of texts) {
    if (/(实习|应届|校招|项目经历|在校)/.test(t)) hit += 1;
  }
  const ratio = Math.round((hit / total) * 100);
  if (ratio >= 60) return `样本中${ratio}%提及实习/校招背景，建议至少1段对口实习并包含可量化成果。`;
  if (ratio >= 30) return `样本中${ratio}%提及实习/项目经历，建议补充岗位相关实践。`;
  if (hit > 0) return `样本中出现实习/项目背景描述，建议提供至少1段相关实践并附成果指标。`;
  return null;
}

function inferQuality(texts, careerName) {
  const scoped = filterTextsForQualityEvidence(texts, careerName);
  const out = {};
  const usedSnippets = new Set();
  for (const [k, cfg] of Object.entries(QUALITY_RULES)) {
    let pieces = pickRefinedEvidence(scoped, cfg.kws, 2, careerName, false, usedSnippets);
    if (careerName === "网络安全工程师" && pieces.length === 0) {
      pieces = pickRefinedEvidence(scoped, cfg.kws, 2, careerName, true, usedSnippets);
    }
    out[k] = pieces.length ? pieces.join(" ｜ ") : null;
  }
  return out;
}

function parseCsvLine(line) {
  const cells = [];
  let current = "";
  let inQuotes = false;
  for (let i = 0; i < line.length; i += 1) {
    const ch = line[i];
    if (ch === "\"") {
      if (inQuotes && line[i + 1] === "\"") {
        current += "\"";
        i += 1;
      } else {
        inQuotes = !inQuotes;
      }
      continue;
    }
    if (ch === "," && !inQuotes) {
      cells.push(current);
      current = "";
      continue;
    }
    current += ch;
  }
  cells.push(current);
  return cells;
}

function parseCsv(content) {
  const rows = [];
  let line = "";
  let inQuotes = false;
  for (let i = 0; i < content.length; i += 1) {
    const ch = content[i];
    if (ch === "\"") {
      if (inQuotes && content[i + 1] === "\"") {
        line += "\"\"";
        i += 1;
      } else {
        inQuotes = !inQuotes;
        line += ch;
      }
      continue;
    }
    if ((ch === "\n" || ch === "\r") && !inQuotes) {
      if (line.trim()) rows.push(parseCsvLine(line));
      line = "";
      if (ch === "\r" && content[i + 1] === "\n") i += 1;
      continue;
    }
    line += ch;
  }
  if (line.trim()) rows.push(parseCsvLine(line));
  return rows;
}

function loadCsvAsRows(filePath) {
  const raw = fs.readFileSync(filePath, "utf8").replace(/^\uFEFF/, "");
  const rows = parseCsv(raw);
  const header = rows[0] || [];
  return rows.slice(1).map((arr) => {
    const obj = {};
    for (let i = 0; i < header.length; i += 1) obj[String(header[i]).trim()] = arr[i] || "";
    return obj;
  });
}

function loadTextsFromCsvFiles(relFiles, rowFilterName) {
  const texts = [];
  const files = new Set();
  let rowTotal = 0;
  for (const fn of relFiles) {
    const fp = path.join(CSV_DIR, fn);
    if (!fs.existsSync(fp)) continue;
    files.add(fn);
    const rows = loadCsvAsRows(fp);
    rowTotal += rows.length;
    for (const r of rows) {
      const raw = stripHtml(r["岗位详情"] || "");
      if (!raw) continue;
      if (rowFilterName && !rowTextMatchesFilter(raw, rowFilterName)) continue;
      texts.push(raw);
    }
  }
  return { texts, files, rowTotal };
}

function applyEvidenceMergeConfig(aggregated) {
  for (const [careerName, cfg] of Object.entries(EVIDENCE_MERGE_CONFIG)) {
    const pack = aggregated.get(careerName) || { texts: [], files: new Set(), sampleCount: 0 };
    const filterName = cfg.strategy === "filter_rows" ? cfg.rowFilter : null;
    let { texts, files, rowTotal } = loadTextsFromCsvFiles(cfg.files, filterName);

    if (cfg.strategy === "filter_rows" && texts.length < 20) {
      const fb = loadTextsFromCsvFiles(cfg.fallbackMergeFiles || cfg.files, null);
      const cap = 350;
      texts = [...texts, ...fb.texts.slice(0, cap)];
      for (const f of fb.files) files.add(f);
      rowTotal += fb.rowTotal;
    }

    pack.texts = [...pack.texts, ...texts];
    for (const f of files) pack.files.add(f);
    pack.sampleCount = (pack.sampleCount || 0) + rowTotal;
    pack.evidenceStrategy = cfg.strategy;
    pack.evidenceNote = cfg.note;
    aggregated.set(careerName, pack);
  }
}

function computeCrossRoleEvidence(fileSet, careerName) {
  const s = [...fileSet].join(" ");
  if (/产品经理|产品/.test(careerName) && /BD|大客户|网络销售|网络客服/.test(s)) return true;
  if (/UI|UX|设计/.test(careerName) && /内容审核/.test(s)) return true;
  return false;
}

function safeParseJsonPayload(raw) {
  if (raw == null) return null;
  try {
    return typeof raw === "string" ? JSON.parse(raw) : raw;
  } catch {
    return null;
  }
}

async function ensureRequirementTable(conn) {
  await conn.query(`
    CREATE TABLE IF NOT EXISTS career_jd_requirements (
      id BIGINT PRIMARY KEY AUTO_INCREMENT,
      career_id INT NOT NULL,
      career_name VARCHAR(255) NOT NULL,
      source_file VARCHAR(255) NOT NULL,
      sample_count INT NOT NULL DEFAULT 0,
      certificate_requirements TEXT NULL,
      internship_requirement TEXT NULL,
      education_requirement VARCHAR(64) NULL,
      major_requirement VARCHAR(255) NULL,
      experience_requirement VARCHAR(64) NULL,
      innovation_evidence TEXT NULL,
      learning_evidence TEXT NULL,
      pressure_evidence TEXT NULL,
      communication_evidence TEXT NULL,
      extracted_payload JSON NULL,
      created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
      updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
      UNIQUE KEY uk_career_jd_requirements_career_id (career_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
  `);
}

function toCell(v) {
  if (v == null) return "【缺失】";
  if (Array.isArray(v)) return v.length ? v.join("；") : "【缺失】";
  const s = String(v).trim();
  return s || "【缺失】";
}

function sanitizeMdText(v, maxLen = 80) {
  const s = String(v || "").replace(/\|/g, "／").replace(/\s+/g, " ").trim();
  if (!s) return "【缺失】";
  return s.length > maxLen ? `${s.slice(0, maxLen)}...` : s;
}

function toMarkdown(rows) {
  const lines = [];
  lines.push("# 10岗位标准画像（CSV证据回写版）");
  lines.push("");
  lines.push("> 数据来源：`careers`、`career_skills`、`skills`、`career_jd_requirements`。");
  lines.push("");
  lines.push(`> **证据说明**：${CAPABILITY_CLUSTER_EXPLANATION}`);
  lines.push("");
  lines.push("| 岗位 | 专业技能(>=5) | 证书要求 | 实习要求 | 创新证据 | 学习证据 | 抗压证据 | 沟通证据 | 学历 | 专业 | 经验 | 证据来源 |");
  lines.push("|---|---|---|---|---|---|---|---|---|---|---|---|");
  for (const r of rows) {
    lines.push(`| ${r.jobName} | ${toCell(r.professionalSkills.map((x) => `${x.skill}(${x.requiredProficiency})`))} | ${toCell(r.certificateRequirements)} | ${sanitizeMdText(r.internshipRequirement)} | ${sanitizeMdText(r.qualityRequirements.innovation)} | ${sanitizeMdText(r.qualityRequirements.learning)} | ${sanitizeMdText(r.qualityRequirements.pressure)} | ${sanitizeMdText(r.qualityRequirements.communication)} | ${toCell(r.educationRequirement)} | ${toCell(r.majorRequirement)} | ${toCell(r.experienceRequirement)} | ${toCell(r.evidence.sourceFiles)} |`);
  }
  return lines.join("\n");
}

async function main() {
  const conn = await mysql.createConnection(DB_CONFIG);
  try {
    await ensureRequirementTable(conn);

    const [careerRows] = await conn.query("SELECT id, career_name, industry FROM careers");
    const careerIdMap = new Map(careerRows.map((r) => [String(r.career_name).trim(), Number(r.id)]));
    const targetSet = new Set(TARGET_CAREERS);

    const files = fs.readdirSync(CSV_DIR).filter((f) => f.endsWith("_岗位数据.csv"));
    const aggregated = new Map();

    for (const file of files) {
      const filePath = path.join(CSV_DIR, file);
      const inferred = inferCareerFromFileName(file);
      if (!inferred || !targetSet.has(inferred)) continue;

      const rows = loadCsvAsRows(filePath);
      const texts = rows.map((r) => stripHtml(r["岗位详情"] || ""));
      const existing = aggregated.get(inferred) || { texts: [], files: new Set(), sampleCount: 0 };
      existing.texts.push(...texts);
      existing.sampleCount += rows.length;
      existing.files.add(file);
      aggregated.set(inferred, existing);
    }

    applyEvidenceMergeConfig(aggregated);

    for (const careerName of TARGET_CAREERS) {
      const pack = aggregated.get(careerName);
      if (!pack) continue;
      const texts = pack.texts.filter(Boolean);
      const certs = inferCerts(texts, careerName);
      const internship = inferInternship(texts, pack.sampleCount);
      const edu = inferEducation(texts);
      const exp = inferExperience(texts);
      const majors = inferMajors(texts);
      const quality = inferQuality(texts, careerName);
      const careerId = careerIdMap.get(careerName);
      if (!careerId) continue;

      const payload = {
        sampleCount: pack.sampleCount,
        sourceFiles: [...pack.files],
        certs,
        internship,
        edu,
        exp,
        majors,
        quality,
        evidenceStrategy: pack.evidenceStrategy || "direct_file",
        evidenceNote: pack.evidenceNote || null,
        capabilityClusterExplanation: CAPABILITY_CLUSTER_EXPLANATION,
        crossRoleEvidence: computeCrossRoleEvidence(pack.files, careerName),
      };

      await conn.query(
        `
        INSERT INTO career_jd_requirements
          (career_id, career_name, source_file, sample_count, certificate_requirements, internship_requirement, education_requirement, major_requirement, experience_requirement, innovation_evidence, learning_evidence, pressure_evidence, communication_evidence, extracted_payload)
        VALUES
          (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        ON DUPLICATE KEY UPDATE
          source_file = VALUES(source_file),
          sample_count = VALUES(sample_count),
          certificate_requirements = VALUES(certificate_requirements),
          internship_requirement = VALUES(internship_requirement),
          education_requirement = VALUES(education_requirement),
          major_requirement = VALUES(major_requirement),
          experience_requirement = VALUES(experience_requirement),
          innovation_evidence = VALUES(innovation_evidence),
          learning_evidence = VALUES(learning_evidence),
          pressure_evidence = VALUES(pressure_evidence),
          communication_evidence = VALUES(communication_evidence),
          extracted_payload = VALUES(extracted_payload)
        `,
        [
          careerId,
          careerName,
          [...pack.files].join("；"),
          pack.sampleCount,
          certs.join("；") || null,
          internship,
          edu,
          majors.join("、") || null,
          exp,
          quality.innovation,
          quality.learning,
          quality.pressure,
          quality.communication,
          JSON.stringify(payload),
        ]
      );
    }

    const [portraitRows] = await conn.query(`
      SELECT
        c.id,
        c.career_name,
        s.skill_name,
        s.skill_type,
        cs.importance,
        cs.required_proficiency,
        r.sample_count,
        r.source_file,
        r.certificate_requirements,
        r.internship_requirement,
        r.education_requirement,
        r.major_requirement,
        r.experience_requirement,
        r.innovation_evidence,
        r.learning_evidence,
        r.pressure_evidence,
        r.communication_evidence,
        r.extracted_payload
      FROM careers c
      LEFT JOIN career_skills cs ON c.id = cs.career_id
      LEFT JOIN skills s ON s.id = cs.skill_id
      LEFT JOIN career_jd_requirements r ON c.id = r.career_id
      WHERE c.career_name IN (${TARGET_CAREERS.map(() => "?").join(",")})
      ORDER BY c.id ASC, cs.importance DESC, s.skill_name ASC
    `, TARGET_CAREERS);

    const grouped = new Map();
    for (const r of portraitRows) {
      const key = Number(r.id);
      if (!grouped.has(key)) {
        grouped.set(key, {
          jobId: key,
          jobName: String(r.career_name || "").trim(),
          professionalSkills: [],
          certificateRequirements: dedup(String(r.certificate_requirements || "").split(/[；;]+/).map((x) => x.trim()).filter(Boolean)),
          internshipRequirement: r.internship_requirement || null,
          qualityRequirements: {
            innovation: r.innovation_evidence || null,
            learning: r.learning_evidence || null,
            pressure: r.pressure_evidence || null,
            communication: r.communication_evidence || null,
          },
          educationRequirement: r.education_requirement || null,
          majorRequirement: r.major_requirement || null,
          experienceRequirement: r.experience_requirement || null,
          evidence: {
            sampleCount: Number(r.sample_count || 0),
            sourceFiles: dedup(String(r.source_file || "").split(/[；;]+/).map((x) => x.trim()).filter(Boolean)),
          },
          extractedPayload: safeParseJsonPayload(r.extracted_payload),
        });
      }
      const g = grouped.get(key);
      const skillName = String(r.skill_name || "").trim();
      if (skillName && Number(r.skill_type) === 0 && !g.professionalSkills.some((x) => x.skill === skillName)) {
        g.professionalSkills.push({
          skill: skillName,
          requiredProficiency: String(r.required_proficiency || "掌握"),
          importance: Number(r.importance || 0),
        });
      }
    }

    const result = [...grouped.values()].map((g) => {
      const { extractedPayload, ...rest } = g;
      const ep = extractedPayload || {};
      return {
        ...rest,
        professionalSkills: g.professionalSkills.sort((a, b) => b.importance - a.importance).slice(0, 10),
        evidenceMeta: {
          capabilityClusterExplanation: CAPABILITY_CLUSTER_EXPLANATION,
          strategy: ep.evidenceStrategy || "direct_file",
          mergeNote: ep.evidenceNote || null,
          crossRoleEvidence: Boolean(ep.crossRoleEvidence),
          sampleCount: g.evidence.sampleCount,
          sourceFiles: g.evidence.sourceFiles,
        },
        dataQuality: {
          professionalSkillCount: g.professionalSkills.length,
          hasMin5ProfessionalSkills: g.professionalSkills.length >= 5,
          hasJdEvidence: g.evidence.sampleCount > 0,
        },
        source: {
          tables: ["careers", "career_skills", "skills", "career_jd_requirements"],
          generatedAt: new Date().toISOString(),
        },
      };
    });

    const outDir = path.join(process.cwd(), "evaluation");
    if (!fs.existsSync(outDir)) fs.mkdirSync(outDir, { recursive: true });
    const jsonPath = path.join(outDir, "10岗位标准画像_CSV证据回写版.json");
    const mdPath = path.join(outDir, "10岗位标准画像_CSV证据回写版.md");
    fs.writeFileSync(jsonPath, JSON.stringify(result, null, 2), "utf8");
    fs.writeFileSync(mdPath, toMarkdown(result), "utf8");

    console.log(`Backfill table: career_jd_requirements`);
    console.log(`Generated: ${jsonPath}`);
    console.log(`Generated: ${mdPath}`);
    console.log(`Rows: ${result.length}`);
  } finally {
    await conn.end();
  }
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});
