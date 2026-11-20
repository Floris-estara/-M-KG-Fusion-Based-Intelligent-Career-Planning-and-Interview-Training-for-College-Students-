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

const ROLE_PROFILES = {
  frontend: {
    certs: ["Web前端开发职业技能等级证书", "阿里云前端性能优化认证", "软考-软件设计师"],
    internship: "至少1段前端开发实习（3个月+），独立负责页面/组件开发，提交可访问作品并有性能优化记录。",
    quality: {
      innovation: "在交互体验或前端性能上提出改进并验证效果。",
      learning: "能快速掌握新框架/工程化工具并落地。",
      pressure: "在迭代高频和排期压缩时按时交付。",
      communication: "与产品、设计、后端高频协同并闭环需求。"
    },
    edu: "本科及以上（优秀项目经历可放宽）",
    major: "计算机、软件工程、数字媒体技术等相关专业优先",
    exp: "0-2年"
  },
  backend: {
    certs: ["软考-系统架构设计师/软件设计师", "阿里云云原生认证", "Oracle Java Programmer"],
    internship: "至少1段后端开发实习（3个月+），参与接口设计、数据库建模、联调与上线保障。",
    quality: {
      innovation: "能在架构、性能或稳定性上提出优化方案。",
      learning: "能快速学习中间件与分布式组件并实践。",
      pressure: "可在高并发故障排查和上线窗口中稳定处理问题。",
      communication: "可与前端/测试/运维进行接口和异常场景沟通。"
    },
    edu: "本科及以上",
    major: "计算机、软件工程、网络工程等相关专业优先",
    exp: "0-3年"
  },
  fullstack: {
    certs: ["软考-软件设计师", "阿里云开发者认证", "数据库开发认证"],
    internship: "至少1段全栈或前后端联动实习（3个月+），完成端到端功能并有上线记录。",
    quality: {
      innovation: "能在全链路交付中做技术选型与方案优化。",
      learning: "跨端技术栈学习迁移速度快。",
      pressure: "多任务并行时可稳定推进并保障质量。",
      communication: "能在前后端/产品/测试间承担桥梁角色。"
    },
    edu: "本科及以上",
    major: "计算机、软件工程相关专业优先",
    exp: "1-3年"
  },
  data: {
    certs: ["Python数据分析师认证", "SQL数据分析认证", "Tableau/PowerBI分析认证"],
    internship: "至少1段数据分析实习（3个月+），完成数据清洗、分析建模、可视化报告并支持业务决策。",
    quality: {
      innovation: "能基于数据洞察提出可执行优化建议。",
      learning: "能持续学习统计/算法方法并用于业务问题。",
      pressure: "在临时数据需求和紧迫汇报节奏下保证分析准确性。",
      communication: "可将分析结论转化为业务可理解表达。"
    },
    edu: "本科及以上",
    major: "统计学、数据科学、计算机、数学等相关专业优先",
    exp: "0-2年"
  },
  ai: {
    certs: ["机器学习工程师认证", "深度学习专项认证", "云平台AI工程认证"],
    internship: "至少1段AI/算法实习（3个月+），参与数据处理、模型训练评估与效果迭代。",
    quality: {
      innovation: "能在模型方案、特征工程或推理效率上提出改进。",
      learning: "能快速跟进新模型并完成实验复现。",
      pressure: "面对实验失败与迭代压力可持续推进。",
      communication: "能向非算法角色解释模型效果和边界。"
    },
    edu: "本科及以上（硕士优先）",
    major: "人工智能、计算机、数学、统计等相关专业优先",
    exp: "0-3年"
  },
  uiux: {
    certs: ["Adobe Certified Professional", "Google UX Design Certificate", "交互设计职业技能证书"],
    internship: "至少1段UI/UX实习（3个月+），输出完整设计流程（调研-原型-视觉-评审）及可落地设计稿。",
    quality: {
      innovation: "可基于用户研究提出创新交互方案。",
      learning: "能快速学习业务场景并转化为设计语言。",
      pressure: "在高频评审和紧周期迭代下保证设计质量。",
      communication: "能高效对齐产品、研发、运营并推动设计落地。"
    },
    edu: "本科及以上",
    major: "视觉传达、交互设计、工业设计、数字媒体等相关专业优先",
    exp: "0-2年"
  },
  product: {
    certs: ["NPDP", "PMP", "CDOA数据分析认证"],
    internship: "至少1段产品实习（3个月+），独立完成需求分析、PRD输出、版本跟进及数据复盘。",
    quality: {
      innovation: "能围绕用户价值设计差异化产品方案。",
      learning: "能快速理解行业与业务并持续迭代策略。",
      pressure: "在多方博弈与排期压力下推进版本落地。",
      communication: "能跨团队协调资源并推动需求闭环。"
    },
    edu: "本科及以上",
    major: "管理科学、计算机、工业工程、经济学等相关专业优先",
    exp: "0-3年"
  },
  testing: {
    certs: ["ISTQB", "软考-软件评测师", "自动化测试工程师认证"],
    internship: "至少1段测试实习（3个月+），参与用例设计、缺陷跟踪、自动化脚本与回归测试。",
    quality: {
      innovation: "能优化测试策略和自动化覆盖。",
      learning: "能快速掌握新业务并抽象测试场景。",
      pressure: "发布窗口和缺陷高峰期保持高质量交付。",
      communication: "能清晰反馈缺陷影响并推动修复闭环。"
    },
    edu: "本科及以上",
    major: "计算机、软件工程、信息安全相关专业优先",
    exp: "0-2年"
  },
  ops: {
    certs: ["RHCE", "Kubernetes CKA", "阿里云ACP云计算认证"],
    internship: "至少1段运维/DevOps实习（3个月+），参与部署、监控、故障排查和应急演练。",
    quality: {
      innovation: "能在自动化运维和稳定性治理上持续优化。",
      learning: "能快速学习云原生与监控体系并实践。",
      pressure: "在故障应急和夜间值班场景下稳定处理问题。",
      communication: "可与开发、测试协同完成发布与回滚。"
    },
    edu: "本科及以上",
    major: "计算机、网络工程、信息安全相关专业优先",
    exp: "0-3年"
  },
  security: {
    certs: ["CISP", "CISSP（加分）", "阿里云安全认证（云安全方向）"],
    internship: "至少1段安全实习（3个月+），参与漏洞扫描/渗透测试/安全策略制定并输出整改报告。",
    quality: {
      innovation: "能设计并验证防护策略提升安全基线。",
      learning: "持续跟进漏洞情报和攻防技术更新。",
      pressure: "在安全事件响应中保持快速判断和处置。",
      communication: "能向研发和业务清晰传达风险与整改建议。"
    },
    edu: "本科及以上",
    major: "信息安全、网络安全、计算机相关专业优先",
    exp: "1-3年"
  },
  generic: {
    certs: ["岗位相关职业资格证书", "行业通用能力认证"],
    internship: "至少1段相关岗位实习（2个月+），有明确职责、过程记录和结果证据。",
    quality: {
      innovation: "能提出并验证改进方案。",
      learning: "能持续学习并迁移新知识。",
      pressure: "在期限约束下稳定交付。",
      communication: "能进行跨角色沟通与协作。"
    },
    edu: "本科及以上",
    major: "相关专业优先",
    exp: "0-2年"
  }
};

const SKILL_FALLBACKS = {
  frontend: ["HTML/CSS", "JavaScript", "TypeScript", "Vue.js", "React", "Webpack/Vite", "前端性能优化"],
  backend: ["Java", "Spring Boot", "MySQL", "Redis", "Docker", "消息队列", "微服务"],
  fullstack: ["Java", "Spring Boot", "JavaScript", "Vue.js", "MySQL", "Redis", "Docker"],
  data: ["SQL", "Python", "数据分析", "统计建模", "数据可视化", "ETL", "BI工具"],
  ai: ["Python", "机器学习", "深度学习", "模型评估", "特征工程", "数据处理", "模型部署"],
  uiux: ["Figma", "Sketch/Adobe XD", "用户研究", "交互设计", "视觉设计", "可用性测试"],
  product: ["需求分析", "PRD撰写", "原型设计", "数据分析", "项目推进", "用户调研"],
  testing: ["测试用例设计", "接口测试", "自动化测试", "缺陷管理", "性能测试", "回归测试"],
  ops: ["Linux", "Docker", "Kubernetes", "CI/CD", "监控告警", "故障排查"],
  security: ["网络安全", "渗透测试", "漏洞扫描", "安全加固", "应急响应", "日志审计"],
  generic: ["岗位核心能力1", "岗位核心能力2", "岗位核心能力3", "岗位核心能力4", "岗位核心能力5"]
};

function classifyRole(careerName = "", industry = "") {
  const name = `${careerName} ${industry}`.toLowerCase();
  if (/前端|web/.test(name)) return "frontend";
  if (/后端|java|服务端/.test(name)) return "backend";
  if (/全栈/.test(name)) return "fullstack";
  if (/数据分析|bi/.test(name)) return "data";
  if (/ai|算法|机器学习|深度学习/.test(name)) return "ai";
  if (/ui|ux|设计/.test(name)) return "uiux";
  if (/产品经理|产品/.test(name)) return "product";
  if (/测试|qa/.test(name)) return "testing";
  if (/运维|devops|sre/.test(name)) return "ops";
  if (/安全|攻防|渗透/.test(name)) return "security";
  return "generic";
}

function isValidProfessionalSkill(name = "") {
  const s = String(name).trim();
  if (!s) return false;
  if (/^通用能力\d+$/.test(s)) return false;
  if (/沟通能力|抗压能力|学习能力|创新能力/.test(s)) return false;
  if (s.length <= 1) return false;
  return true;
}

function toMarkdown(portraits) {
  const lines = [];
  lines.push("# 可验收岗位标准画像（10个）");
  lines.push("");
  lines.push("| 岗位 | 行业 | 专业技能(>=5) | 证书要求 | 实习要求 | 创新要求 | 学习要求 | 抗压要求 | 沟通要求 | 学历 | 专业 | 经验 |");
  lines.push("|---|---|---|---|---|---|---|---|---|---|---|---|");
  for (const p of portraits) {
    lines.push(
      `| ${p.jobName} | ${p.industry || "-"} | ${p.professionalSkills.map((x) => `${x.skill}(${x.requiredProficiency})`).join("；")} | ${p.certificateRequirements.join("；")} | ${p.internshipRequirement} | ${p.qualityRequirements.innovation} | ${p.qualityRequirements.learning} | ${p.qualityRequirements.pressure} | ${p.qualityRequirements.communication} | ${p.educationRequirement} | ${p.majorRequirement} | ${p.experienceRequirement} |`
    );
  }
  return lines.join("\n");
}

async function main() {
  const conn = await mysql.createConnection(DB_CONFIG);
  try {
    const [rows] = await conn.query(
      `SELECT
         c.id,
         c.career_name,
         c.industry,
         c.salary_range,
         c.demand_trend,
         s.skill_name,
         cs.importance,
         cs.required_proficiency
       FROM careers c
       LEFT JOIN career_skills cs ON c.id = cs.career_id
       LEFT JOIN skills s ON s.id = cs.skill_id
       ORDER BY c.id ASC, cs.importance DESC, s.skill_name ASC`
    );

    const grouped = new Map();
    for (const r of rows) {
      const id = Number(r.id);
      if (!grouped.has(id)) {
        grouped.set(id, {
          jobId: id,
          jobName: r.career_name,
          industry: r.industry,
          salaryRange: r.salary_range,
          demandTrend: r.demand_trend,
          skills: [],
        });
      }
      if (r.skill_name) {
        grouped.get(id).skills.push({
          skill: String(r.skill_name).trim(),
          importance: Number(r.importance || 0),
          requiredProficiency: String(r.required_proficiency || "掌握"),
        });
      }
    }

    const selected = [...grouped.values()].slice(0, 10);
    const portraits = selected.map((x) => {
      const role = classifyRole(x.jobName, x.industry);
      const profile = ROLE_PROFILES[role] || ROLE_PROFILES.generic;
      const dedup = new Map();
      for (const s of x.skills) {
        if (!isValidProfessionalSkill(s.skill)) continue;
        if (!dedup.has(s.skill)) dedup.set(s.skill, s);
      }
      const topSkills = [...dedup.values()]
        .sort((a, b) => b.importance - a.importance)
        .slice(0, 8);
      const fallbackSkills = SKILL_FALLBACKS[role] || SKILL_FALLBACKS.generic;
      while (topSkills.length < 5) {
        const fb = fallbackSkills[topSkills.length % fallbackSkills.length];
        topSkills.push({
          skill: fb,
          importance: 2,
          requiredProficiency: "掌握"
        });
      }
      return {
        jobId: x.jobId,
        jobName: x.jobName,
        industry: x.industry || "",
        salaryRange: x.salaryRange || "",
        demandTrend: x.demandTrend || "",
        professionalSkills: topSkills,
        certificateRequirements: profile.certs,
        internshipRequirement: profile.internship,
        qualityRequirements: profile.quality,
        educationRequirement: profile.edu,
        majorRequirement: profile.major,
        experienceRequirement: profile.exp,
        source: {
          dbCareerTable: "careers",
          dbSkillTable: "career_skills + skills",
          roleProfile: role,
          skillSource: topSkills.some((s) => !dedup.has(s.skill)) ? "db+role_fallback" : "db_only",
          generatedAt: new Date().toISOString(),
        },
      };
    });

    const outDir = path.join(process.cwd(), "evaluation");
    if (!fs.existsSync(outDir)) fs.mkdirSync(outDir, { recursive: true });
    const jsonPath = path.join(outDir, "10岗位标准画像.json");
    const mdPath = path.join(outDir, "10岗位标准画像.md");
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
