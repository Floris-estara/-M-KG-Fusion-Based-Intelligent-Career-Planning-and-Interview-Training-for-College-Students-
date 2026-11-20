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

function splitTokens(raw = "") {
  return [...new Set(String(raw || "")
    .split(/[;,，、\/\n\r]+/)
    .map((s) => s.trim())
    .filter(Boolean))];
}

function pickQuality(softSkills, keywords) {
  const hit = softSkills.find((s) => keywords.some((k) => s.includes(k)));
  return hit || null;
}

function toCell(v) {
  if (v == null) return "【缺失】";
  if (Array.isArray(v)) return v.length ? v.join("；") : "【缺失】";
  const s = String(v).trim();
  return s ? s : "【缺失】";
}

function toMarkdown(rows) {
  const lines = [];
  lines.push("# 10岗位标准画像（严格知识图谱/数据库原始）");
  lines.push("");
  lines.push("> 仅使用当前库中可查询字段；无数据字段统一标注【缺失】。");
  lines.push("");
  lines.push("| 岗位 | 行业 | 专业技能(>=5) | 证书要求(库中) | 实习要求(库中) | 创新(库中) | 学习(库中) | 抗压(库中) | 沟通(库中) | 学历(库中) | 专业(库中) | 经验(库中) |");
  lines.push("|---|---|---|---|---|---|---|---|---|---|---|---|");
  for (const r of rows) {
    lines.push(
      `| ${r.jobName} | ${toCell(r.industry)} | ${toCell(r.professionalSkills.map((x) => `${x.skill}(${x.requiredProficiency})`))} | ${toCell(r.certificateRequirements)} | ${toCell(r.internshipRequirement)} | ${toCell(r.qualityRequirements.innovation)} | ${toCell(r.qualityRequirements.learning)} | ${toCell(r.qualityRequirements.pressure)} | ${toCell(r.qualityRequirements.communication)} | ${toCell(r.educationRequirement)} | ${toCell(r.majorRequirement)} | ${toCell(r.experienceRequirement)} |`
    );
  }
  return lines.join("\n");
}

async function main() {
  const conn = await mysql.createConnection(DB_CONFIG);
  try {
    const [rows] = await conn.query(`
      SELECT
        c.id,
        c.career_name,
        c.industry,
        c.salary_range,
        c.demand_trend,
        s.skill_name,
        s.skill_type,
        s.category,
        cs.importance,
        cs.required_proficiency
      FROM careers c
      LEFT JOIN career_skills cs ON c.id = cs.career_id
      LEFT JOIN skills s ON s.id = cs.skill_id
      ORDER BY c.id ASC, cs.importance DESC, s.skill_name ASC
    `);

    const [certRows] = await conn.query(`
      SELECT cmr.top1_job AS career_name, cga.required_certificate
      FROM career_match_result cmr
      JOIN career_gap_analysis cga ON cmr.match_id = cga.match_id
      WHERE cmr.top1_job IS NOT NULL AND cmr.top1_job <> ''
    `);

    const certMap = new Map();
    for (const r of certRows) {
      const key = String(r.career_name || "").trim();
      if (!key) continue;
      const arr = certMap.get(key) || [];
      arr.push(...splitTokens(r.required_certificate));
      certMap.set(key, [...new Set(arr)]);
    }

    const grouped = new Map();
    for (const r of rows) {
      const id = Number(r.id);
      if (!grouped.has(id)) {
        grouped.set(id, {
          jobId: id,
          jobName: String(r.career_name || "").trim(),
          industry: String(r.industry || "").trim(),
          salaryRange: String(r.salary_range || "").trim(),
          demandTrend: String(r.demand_trend || "").trim(),
          professionalSkills: [],
          softSkills: []
        });
      }
      const g = grouped.get(id);
      const skillName = String(r.skill_name || "").trim();
      if (!skillName) continue;
      if (Number(r.skill_type) === 0) {
        if (!g.professionalSkills.some((x) => x.skill === skillName)) {
          g.professionalSkills.push({
            skill: skillName,
            requiredProficiency: String(r.required_proficiency || "掌握"),
            importance: Number(r.importance || 0),
            category: String(r.category || "")
          });
        }
      } else if (Number(r.skill_type) === 1) {
        if (!g.softSkills.includes(skillName)) g.softSkills.push(skillName);
      }
    }

    const portraits = [...grouped.values()].slice(0, 10).map((g) => {
      const prof = g.professionalSkills.sort((a, b) => b.importance - a.importance);
      return {
        jobId: g.jobId,
        jobName: g.jobName,
        industry: g.industry || null,
        salaryRange: g.salaryRange || null,
        demandTrend: g.demandTrend || null,
        professionalSkills: prof,
        certificateRequirements: certMap.get(g.jobName) || null,
        internshipRequirement: null,
        qualityRequirements: {
          innovation: pickQuality(g.softSkills, ["创新"]),
          learning: pickQuality(g.softSkills, ["学习"]),
          pressure: pickQuality(g.softSkills, ["抗压"]),
          communication: pickQuality(g.softSkills, ["沟通", "协作"])
        },
        educationRequirement: null,
        majorRequirement: null,
        experienceRequirement: null,
        dataQuality: {
          professionalSkillCount: prof.length,
          hasMin5ProfessionalSkills: prof.length >= 5,
          missingFields: [
            ...(certMap.get(g.jobName) ? [] : ["certificateRequirements"]),
            "internshipRequirement",
            ...(pickQuality(g.softSkills, ["创新"]) ? [] : ["quality.innovation"]),
            ...(pickQuality(g.softSkills, ["学习"]) ? [] : ["quality.learning"]),
            ...(pickQuality(g.softSkills, ["抗压"]) ? [] : ["quality.pressure"]),
            ...(pickQuality(g.softSkills, ["沟通", "协作"]) ? [] : ["quality.communication"]),
            "educationRequirement",
            "majorRequirement",
            "experienceRequirement"
          ]
        },
        source: {
          tables: ["careers", "career_skills", "skills", "career_match_result", "career_gap_analysis"],
          strictMode: true,
          generatedAt: new Date().toISOString()
        }
      };
    });

    const outDir = path.join(process.cwd(), "evaluation");
    if (!fs.existsSync(outDir)) fs.mkdirSync(outDir, { recursive: true });
    const jsonPath = path.join(outDir, "10岗位标准画像_严格原始.json");
    const mdPath = path.join(outDir, "10岗位标准画像_严格原始.md");
    fs.writeFileSync(jsonPath, JSON.stringify(portraits, null, 2), "utf8");
    fs.writeFileSync(mdPath, toMarkdown(portraits), "utf8");
    console.log(`Generated: ${jsonPath}`);
    console.log(`Generated: ${mdPath}`);
    console.log(`Count: ${portraits.length}`);
  } finally {
    await conn.end();
  }
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});
