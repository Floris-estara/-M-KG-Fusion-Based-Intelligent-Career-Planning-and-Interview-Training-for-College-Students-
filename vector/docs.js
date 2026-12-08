/**
 * 共享文档构建：从 MySQL 加载职业/技能/资源，做数据增强（补上下文 + 同义别名）
 * 供 ingest.js 和 hybrid.js 复用，保证向量和 BM25 用同一份文档文本
 */
require('dotenv').config({ path: require('path').join(__dirname, '..', '.env') });
const mysql = require('mysql2/promise');
const neo4j = require('neo4j-driver');

const mysqlCfg = {
  host: process.env.MYSQL_HOST || '127.0.0.1',
  port: Number(process.env.MYSQL_PORT || 3306),
  user: process.env.MYSQL_USER || 'root',
  password: process.env.MYSQL_PASSWORD || '',
  database: process.env.MYSQL_DATABASE || 'coursedesign202312010708',
};

// 同义别名：canonical 名 → 追加的检索词（提升关键词命中）
const ALIASES = {
  // 技能
  'Kubernetes': 'K8s k8s 容器编排',
  'HTML/CSS': 'HTML CSS 网页 前端页面 布局',
  'JavaScript': 'JS 前端脚本',
  'Vue.js': 'Vue 前端框架',
  'React': 'React 前端框架',
  'TypeScript': 'TS 类型安全',
  'Spring Boot': 'SpringBoot Java后端框架',
  'Spring': 'Spring Java框架',
  'MyBatis': 'ORM 持久层',
  'MySQL': 'SQL 关系型数据库',
  'PostgreSQL': 'PG 关系型数据库',
  'Redis': '缓存 NoSQL',
  'MongoDB': '文档数据库 NoSQL',
  'Linux': '运维 服务器系统',
  'Docker': '容器化 部署',
  'CI/CD': '持续集成 持续部署 自动化',
  'NLP': '自然语言处理 文本处理',
  '大模型': 'LLM 大语言模型',
  '机器学习': 'machine learning',
  '数据分析': '数据统计 分析',
  '数据可视化': '图表 报表',
  'ETL': '数据抽取 转换 加载',
  '数据仓库': '数仓',
  '自动化测试': '测试脚本 自动化',
  '网络安全': '安全 防护',
  '区块链': '分布式账本',
  'Android': '安卓 移动端',
  'iOS': '苹果 移动端',
  '鸿蒙': 'HarmonyOS 华为',
  '单片机': 'MCU 嵌入式',
  'FPGA': '可编程逻辑 硬件',
  'C/C++': 'C语言 C++ 系统编程',
  '渗透测试': '安全测试 漏洞',
  'Go': 'Golang 后端语言',
  // 职业
  '前端开发工程师': 'Web开发 网页开发 H5开发',
  '后端开发工程师': '服务端开发 服务器开发',
  'Java开发工程师': 'Java后端 服务端',
  '数据分析师': '数据分析 BI',
  '算法工程师': '机器学习算法 模型',
  '测试工程师': '软件测试 QA 质量保障',
  '运维工程师': '系统运维 服务器运维',
  '网络安全工程师': '安全工程师 渗透',
  '全栈开发工程师': '全栈 前后端',
  '游戏开发工程师': '游戏开发 Unity Cocos',
};

let cachedDocs = null;
let cachedGraph = null;
async function loadDocs() {
  if (cachedDocs) return cachedDocs;
  const conn = await mysql.createConnection(mysqlCfg);
  const [careers] = await conn.query('SELECT id, career_name, industry, description, salary_range, demand_trend FROM careers');
  const [skills] = await conn.query('SELECT id, skill_name, skill_type, category, description FROM skills');
  const [resources] = await conn.query('SELECT id, resource_name, resource_type, description FROM resource');
  const [rel] = await conn.query('SELECT career_id, skill_id FROM career_skills');
  await conn.end();

  const careerById = new Map(careers.map((c) => [c.id, c]));
  const skillById = new Map(skills.map((s) => [s.id, s]));

  // 职业↔技能 双向关联
  const careerSkillIds = new Map();
  const skillCareerIds = new Map();
  for (const r of rel) {
    if (!careerSkillIds.has(r.career_id)) careerSkillIds.set(r.career_id, []);
    careerSkillIds.get(r.career_id).push(r.skill_id);
    if (!skillCareerIds.has(r.skill_id)) skillCareerIds.set(r.skill_id, []);
    skillCareerIds.get(r.skill_id).push(r.career_id);
  }

  const docs = [];
  for (const c of careers) {
    const skillNames = (careerSkillIds.get(c.id) || []).slice(0, 10).map((sid) => skillById.get(sid)?.skill_name).filter(Boolean);
    const alias = ALIASES[c.career_name] || '';
    const text = `职业：${c.career_name}。行业：${c.industry || ''}。${c.description || ''} 薪资：${c.salary_range || ''} 前景：${c.demand_trend || ''}。所需技能：${skillNames.join('、')}。${alias}`;
    docs.push({ id: `career:${c.id}`, type: 'career', name: c.career_name, text });
  }
  for (const s of skills) {
    const careerNames = (skillCareerIds.get(s.id) || []).slice(0, 8).map((cid) => careerById.get(cid)?.career_name).filter(Boolean);
    const alias = ALIASES[s.skill_name] || '';
    const text = `技能：${s.skill_name}。分类：${s.category || ''}。${s.description || ''}。相关职业：${careerNames.join('、')}。${alias}`;
    docs.push({ id: `skill:${s.id}`, type: 'skill', name: s.skill_name, text });
  }
  for (const r of resources) {
    const text = `资源：${r.resource_name}。类型：${r.resource_type || ''}。${r.description || ''}`;
    docs.push({ id: `resource:${r.id}`, type: 'resource', name: r.resource_name, text });
  }

  cachedDocs = docs;
  cachedGraph = { careerSkillIds, skillCareerIds, careerById, skillById };
  return docs;
}

/** 返回图谱关系（职业↔技能邻接 + id↔对象映射），供图谱召回复用 */
async function loadGraph() {
  if (!cachedGraph) await loadDocs();
  return cachedGraph;
}

// 职业→职业路径（Neo4j NEXT_ROLE / CAN_SWITCH_TO）
let cachedPaths = null;
async function loadCareerPaths() {
  if (cachedPaths) return cachedPaths;
  const driver = neo4j.driver(
    process.env.NEO4J_URI || 'bolt://localhost:7687',
    neo4j.auth.basic(process.env.NEO4J_USER || 'neo4j', process.env.NEO4J_PASSWORD || 'neo4j123456')
  );
  const session = driver.session();
  try {
    const result = await session.run(
      'MATCH (c:Career)-[r:NEXT_ROLE|CAN_SWITCH_TO]->(c2:Career) RETURN c.name AS f, c2.name AS t'
    );
    const map = new Map();
    for (const rec of result.records) {
      const f = rec.get('f'), t = rec.get('t');
      if (!map.has(f)) map.set(f, new Set());
      map.get(f).add(t);
    }
    cachedPaths = map;
    return map;
  } finally {
    await session.close();
    await driver.close();
  }
}

module.exports = { loadDocs, loadGraph, loadCareerPaths };
