const fs = require("fs");
const path = require("path");
const mysql = require("mysql2/promise");
const XLSX = require("xlsx");

const DB_CONFIG = {
  host: process.env.MYSQL_HOST || "YOUR-DB-HOST",
  port: Number(process.env.MYSQL_PORT || 43306),
  user: process.env.MYSQL_USER || "202312010708",
  password: process.env.MYSQL_PASSWORD || "",
  database: process.env.MYSQL_DATABASE || "coursedesign202312010708",
};

const JD_FILE = path.join(process.cwd(), "a13基于AI的大学生职业规划智能体-JD采样数据 (1).csv");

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

function loadJdRows() {
  const wb = XLSX.readFile(JD_FILE, { raw: false, codepage: 65001 });
  const ws = wb.Sheets[wb.SheetNames[0]];
  return XLSX.utils.sheet_to_json(ws, { header: 1, defval: "" });
}

function matchRowsByCareer(rows, careerName) {
  const tokens = tokenizeCareerName(careerName);
  return rows.filter((r, i) => {
    if (i === 0) return false;
    const title = normalizeText(r[0]);
    const text = normalizeText(`${r[0]} ${r[3]} ${r[8]} ${r[10]}`);
    if (title.includes(normalizeText(careerName))) return true;
    return tokens.length ? tokens.some((t) => text.includes(t)) : false;
  });
}

function countKeywords(texts, keywords) {
  let hit = 0;
  for (const t of texts) {
    const s = normalizeText(t);
    if (keywords.some((k) => s.includes(normalizeText(k)))) hit++;
  }
  return hit;
}

function topCertsFromTexts(texts) {
  const certLexicon = [
    "pmp", "npdp", "cda", "cdoa", "tableau", "power bi", "oracle",
    "aws", "rhce", "cka", "cissp", "cisp", "istqb", "软考", "教师资格证", "计算机二级",
    "阿里云", "腾讯云", "adobe", "google ux"
  ];
  const hits = new Map();
  for (const t of texts) {
    const s = normalizeText(t);
    for (const c of certLexicon) {
      if (s.includes(normalizeText(c))) hits.set(c, (hits.get(c) || 0) + 1);
    }
  }
  return [...hits.entries()].sort((a, b) => b[1] - a[1]).slice(0, 3).map(([k]) => k.toUpperCase());
}

function inferEducation(texts) {
  const rank = ["博士", "硕士", "本科", "大专"];
  const counts = new Map(rank.map((r) => [r, 0]));
  for (const t of texts) {
    for (const r of rank) if (String(t).includes(r)) counts.set(r, counts.get(r) + 1);
  }
  const sorted = [...counts.entries()].sort((a, b) => b[1] - a[1]);
  return sorted[0][1] > 0 ? `${sorted[0][0]}及以上` : null;
}

function inferExperience(texts) {
  const ranges = new Map();
  for (const t of texts) {
    const s = String(t || "");
    const m = s.match(/(\d)\s*[-~至]\s*(\d)\s*年/);
    const n = s.match(/(\d)\s*年.*经验|经验.*(\d)\s*年/);
    if (m) ranges.set(`${m[1]}-${m[2]}年`, (ranges.get(`${m[1]}-${m[2]}年`) || 0) + 1);
    else if (n) {
      const v = n[1] || n[2];
      ranges.set(`${v}+年`, (ranges.get(`${v}+年`) || 0) + 1);
    }
  }
  if (!ranges.size) return null;
  return [...ranges.entries()].sort((a, b) => b[1] - a[1])[0][0];
}

function inferMajor(texts) {
  const majors = ["计算机", "软件工程", "信息安全", "数学", "统计", "设计", "工业设计", "管理", "市场营销", "电子信息"];
  const hit = new Map();
  for (const t of texts) {
    const s = String(t || "");
    for (const m of majors) if (s.includes(m)) hit.set(m, (hit.get(m) || 0) + 1);
  }
  return hit.size ? [...hit.entries()].sort((a, b) => b[1] - a[1]).slice(0, 3).map(([k]) => k).join("、") : null;
}

function inferInternshipRequirement(texts, total) {
  const hit = countKeywords(texts, ["实习", "应届", "校招", "项目经历", "在校"]);
  if (!total) return null;
  const ratio = Math.round((hit / total) * 100);
  if (ratio >= 60) return `JD样本中 ${ratio}% 提及实习/校招背景，建议至少1段相关实习并有可量化产出。`;
  if (ratio >= 30) return `JD样本中 ${ratio}% 提及实习/项目经历，建议补充相关实践经历。`;
  return null;
}

function inferQualityRequirements(texts, total) {
  const q = (kws, label) => {
    const hit = countKeywords(texts, kws);
    if (!total || hit === 0) return null;
    const ratio = Math.round((hit / total) * 100);
    return `${label}相关要求在JD样本中出现 ${ratio}%`;
  };
  return {
    innovation: q(["创新", "优化", "改进", "创意"], "创新"),
    learning: q(["学习", "成长", "钻研", "自驱"], "学习"),
    pressure: q(["抗压", "高强度", "deadline", "应急"], "抗压"),
    communication: q(["沟通", "协作", "跨部门", "表达"], "沟通"),
  };
}

function toMarkdown(rows) {
  const lines = [];
  lines.push("# 10岗位标准画像（基于JD证据补全）");
  lines.push("");
  lines.push("| 岗位 | 专业技能(>=5) | 证书要求(JD证据) | 实习要求(JD证据) | 创新 | 学习 | 抗压 | 沟通 | 学历 | 专业 | 经验 | JD命中样本 |");
  lines.push("|---|---|---|---|---|---|---|---|---|---|---|---|");
  for (const r of rows) {
    lines.push(
      `| ${r.jobName} | ${r.professionalSkills.map((x) => `${x.skill}(${x.requiredProficiency})`).join("；")} | ${(r.certificateRequirements || []).join("；") || "【缺失】"} | ${r.internshipRequirement || "【缺失】"} | ${r.qualityRequirements.innovation || "【缺失】"} | ${r.qualityRequirements.learning || "【缺失】"} | ${r.qualityRequirements.pressure || "【缺失】"} | ${r.qualityRequirements.communication || "【缺失】"} | ${r.educationRequirement || "【缺失】"} | ${r.majorRequirement || "【缺失】"} | ${r.experienceRequirement || "【缺失】"} | ${r.evidence.jdMatchedCount} |`
    );
  }
  return lines.join("\n");
}

async function main() {
  const jdRows = loadJdRows();
  const conn = await mysql.createConnection(DB_CONFIG);
  try {
    const [rows] = await conn.query(`
      SELECT c.id,c.career_name,c.industry,c.salary_range,c.demand_trend,s.skill_name,s.skill_type,s.category,cs.importance,cs.required_proficiency
      FROM careers c
      LEFT JOIN career_skills cs ON c.id=cs.career_id
      LEFT JOIN skills s ON s.id=cs.skill_id
      ORDER BY c.id ASC, cs.importance DESC, s.skill_name ASC
    `);
    const grouped = new Map();
    for (const r of rows) {
      const id = Number(r.id);
      if (!grouped.has(id)) grouped.set(id, { jobId: id, jobName: r.career_name, industry: r.industry, skills: [] });
      if (r.skill_name && Number(r.skill_type) === 0) grouped.get(id).skills.push({
        skill: String(r.skill_name).trim(),
        requiredProficiency: String(r.required_proficiency || "掌握"),
        importance: Number(r.importance || 0)
      });
    }
    const selected = [...grouped.values()].slice(0, 10);
    const out = selected.map((x) => {
      const dedup = new Map();
      for (const s of x.skills) if (!dedup.has(s.skill)) dedup.set(s.skill, s);
      const professionalSkills = [...dedup.values()].sort((a, b) => b.importance - a.importance).slice(0, 10);
      const matched = matchRowsByCareer(jdRows, x.jobName);
      const texts = matched.map((r) => `${r[0]} ${r[3]} ${r[8]} ${r[10]}`);
      return {
        jobId: x.jobId,
        jobName: x.jobName,
        industry: x.industry,
        professionalSkills,
        certificateRequirements: topCertsFromTexts(texts),
        internshipRequirement: inferInternshipRequirement(texts, matched.length),
        qualityRequirements: inferQualityRequirements(texts, matched.length),
        educationRequirement: inferEducation(texts),
        majorRequirement: inferMajor(texts),
        experienceRequirement: inferExperience(texts),
        evidence: {
          jdFile: path.basename(JD_FILE),
          jdMatchedCount: matched.length
        }
      };
    });

    const outDir = path.join(process.cwd(), "evaluation");
    if (!fs.existsSync(outDir)) fs.mkdirSync(outDir, { recursive: true });
    const jsonPath = path.join(outDir, "10岗位标准画像_JD证据补全.json");
    const mdPath = path.join(outDir, "10岗位标准画像_JD证据补全.md");
    fs.writeFileSync(jsonPath, JSON.stringify(out, null, 2), "utf8");
    fs.writeFileSync(mdPath, toMarkdown(out), "utf8");
    console.log(`Generated: ${jsonPath}`);
    console.log(`Generated: ${mdPath}`);
  } finally {
    await conn.end();
  }
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});
