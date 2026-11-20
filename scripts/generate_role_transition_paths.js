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

const BASE_ROLES = [
  "前端开发工程师",
  "后端开发工程师",
  "测试工程师",
  "数据分析师",
  "运维工程师",
];

function toSet(arr) {
  return new Set(arr || []);
}

function intersect(a, b) {
  const out = [];
  for (const x of a) if (b.has(x)) out.push(x);
  return out;
}

function diff(a, b) {
  const out = [];
  for (const x of a) if (!b.has(x)) out.push(x);
  return out;
}

function pct(n) {
  return `${Math.round(n * 100)}%`;
}

function toMarkdown(rows) {
  const lines = [];
  lines.push("# 5个岗位 × 2条换岗路径（基于知识图谱）");
  lines.push("");
  lines.push("> 数据来源：`careers`、`career_skills`、`skills`（仅使用库内真实技能关系计算）。");
  lines.push("");
  lines.push("| 源岗位 | 目标岗位 | 路径序号 | 技能重叠率 | 可复用技能（证据） | 需补齐技能（差距） | 推荐原因 |");
  lines.push("|---|---|---:|---:|---|---|---|");
  for (const r of rows) {
    lines.push(
      `| ${r.sourceRole} | ${r.targetRole} | ${r.pathRank} | ${r.overlapRate} | ${r.sharedSkills.join("、") || "【缺失】"} | ${r.gapSkills.join("、") || "【缺失】"} | ${r.reason} |`
    );
  }
  return lines.join("\n");
}

async function main() {
  const conn = await mysql.createConnection(DB_CONFIG);
  try {
    const [rows] = await conn.query(`
      SELECT
        c.id AS career_id,
        c.career_name,
        s.skill_name,
        cs.importance
      FROM careers c
      LEFT JOIN career_skills cs ON c.id = cs.career_id
      LEFT JOIN skills s ON s.id = cs.skill_id
      WHERE s.skill_name IS NOT NULL AND s.skill_type = 0
      ORDER BY c.id ASC, cs.importance DESC, s.skill_name ASC
    `);

    const byCareer = new Map();
    for (const r of rows) {
      const name = String(r.career_name || "").trim();
      if (!byCareer.has(name)) byCareer.set(name, []);
      const list = byCareer.get(name);
      const s = String(r.skill_name || "").trim();
      if (s && !list.includes(s)) list.push(s);
    }

    const allCareers = [...byCareer.keys()];
    const output = [];

    for (const sourceRole of BASE_ROLES) {
      const sourceSkills = byCareer.get(sourceRole) || [];
      const sourceSet = toSet(sourceSkills);
      const candidates = [];

      for (const targetRole of allCareers) {
        if (targetRole === sourceRole) continue;
        const targetSkills = byCareer.get(targetRole) || [];
        if (!targetSkills.length) continue;
        const targetSet = toSet(targetSkills);
        const shared = intersect(sourceSet, targetSet);
        const gaps = diff(targetSet, sourceSet);
        const overlapRateNum = shared.length / Math.max(1, targetSet.size);
        const score = shared.length * 3 + overlapRateNum * 10 - gaps.length * 0.3;
        candidates.push({
          sourceRole,
          targetRole,
          sharedSkills: shared.slice(0, 6),
          gapSkills: gaps.slice(0, 6),
          overlapRateNum,
          score,
        });
      }

      candidates.sort((a, b) => b.score - a.score);
      const top2 = candidates.slice(0, 2);
      top2.forEach((x, idx) => {
        output.push({
          sourceRole: x.sourceRole,
          targetRole: x.targetRole,
          pathRank: idx + 1,
          overlapRate: pct(x.overlapRateNum),
          sharedSkills: x.sharedSkills,
          gapSkills: x.gapSkills,
          reason:
            x.sharedSkills.length >= 3
              ? `重叠技能 ${x.sharedSkills.length} 项，迁移成本较低。`
              : "核心技能有交集，可通过补齐差距技能转岗。",
        });
      });
    }

    const outDir = path.join(process.cwd(), "evaluation");
    if (!fs.existsSync(outDir)) fs.mkdirSync(outDir, { recursive: true });
    const jsonPath = path.join(outDir, "5岗位_2条换岗路径_可验收.json");
    const mdPath = path.join(outDir, "5岗位_2条换岗路径_可验收.md");
    fs.writeFileSync(jsonPath, JSON.stringify(output, null, 2), "utf8");
    fs.writeFileSync(mdPath, toMarkdown(output), "utf8");
    console.log(`Generated: ${jsonPath}`);
    console.log(`Generated: ${mdPath}`);
    console.log(`Rows: ${output.length}`);
  } finally {
    await conn.end();
  }
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});

