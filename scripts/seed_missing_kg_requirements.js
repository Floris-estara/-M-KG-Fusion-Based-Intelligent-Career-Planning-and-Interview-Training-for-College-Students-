const mysql = require("mysql2/promise");

const DB_CONFIG = {
  host: process.env.MYSQL_HOST || "YOUR-DB-HOST",
  port: Number(process.env.MYSQL_PORT || 43306),
  user: process.env.MYSQL_USER || "202312010708",
  password: process.env.MYSQL_PASSWORD || "",
  database: process.env.MYSQL_DATABASE || "coursedesign202312010708",
};

const COMMON_SOFT = ["创新能力", "学习能力", "抗压能力", "沟通能力"];
const TARGETS = {
  "前端开发工程师": { professional: [], soft: COMMON_SOFT },
  "后端开发工程师": { professional: [], soft: COMMON_SOFT },
  "全栈开发工程师": { professional: [], soft: COMMON_SOFT },
  "数据分析师": { professional: ["统计建模"], soft: COMMON_SOFT },
  "AI工程师": { professional: [], soft: COMMON_SOFT },
  "UI/UX设计师": {
    professional: ["交互设计", "视觉设计", "用户研究"],
    soft: COMMON_SOFT,
  },
  "产品经理": {
    professional: ["产品规划", "竞品分析", "用户调研", "PRD撰写", "原型设计"],
    soft: COMMON_SOFT,
  },
  "测试工程师": {
    professional: ["自动化测试", "接口测试", "性能测试", "回归测试", "缺陷管理"],
    soft: COMMON_SOFT,
  },
  "运维工程师": {
    professional: ["Linux运维", "Docker", "Kubernetes", "监控告警", "故障排查"],
    soft: COMMON_SOFT,
  },
  "网络安全工程师": {
    professional: ["网络安全", "渗透测试", "漏洞扫描", "安全加固", "应急响应"],
    soft: COMMON_SOFT,
  },
};

function categoryByCareer(careerName) {
  if (careerName.includes("设计")) return "设计技能";
  if (careerName.includes("产品")) return "产品技能";
  if (careerName.includes("安全")) return "安全技术";
  if (careerName.includes("测试")) return "测试技术";
  if (careerName.includes("运维")) return "运维技术";
  return "工程技术";
}

async function main() {
  const conn = await mysql.createConnection(DB_CONFIG);
  try {
    const names = Object.keys(TARGETS);
    const placeholders = names.map(() => "?").join(",");
    const [careers] = await conn.query(
      `SELECT id, career_name FROM careers WHERE career_name IN (${placeholders})`,
      names
    );
    const careerMap = new Map(careers.map((c) => [c.career_name, Number(c.id)]));

    async function ensureSkill(name, skillType, category, proficiency) {
      const [rows] = await conn.query(
        "SELECT id FROM skills WHERE skill_name = ? LIMIT 1",
        [name]
      );
      if (rows.length > 0) return Number(rows[0].id);
      const [ret] = await conn.query(
        `INSERT INTO skills(skill_name, skill_type, category, description, proficiency, created_at, updated_at)
         VALUES(?,?,?,?,?,NOW(),NOW())`,
        [name, skillType, category, `${name}（补齐验收要求）`, proficiency]
      );
      return Number(ret.insertId);
    }

    async function ensureCareerSkill(careerId, skillId, importance, requiredProficiency) {
      const [rows] = await conn.query(
        "SELECT id FROM career_skills WHERE career_id = ? AND skill_id = ? LIMIT 1",
        [careerId, skillId]
      );
      if (rows.length > 0) return;
      await conn.query(
        `INSERT INTO career_skills(career_id, skill_id, importance, required_proficiency)
         VALUES(?,?,?,?)`,
        [careerId, skillId, importance, requiredProficiency]
      );
    }

    for (const [careerName, cfg] of Object.entries(TARGETS)) {
      const careerId = careerMap.get(careerName);
      if (!careerId) continue;
      for (const skill of cfg.professional) {
        const sid = await ensureSkill(skill, 0, categoryByCareer(careerName), "熟练");
        await ensureCareerSkill(careerId, sid, 3, "熟练");
      }
      for (const skill of cfg.soft) {
        const sid = await ensureSkill(skill, 1, "通用能力", "熟练");
        await ensureCareerSkill(careerId, sid, 2, "熟练");
      }
    }
    console.log("KG requirement seed done.");
  } finally {
    await conn.end();
  }
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});
