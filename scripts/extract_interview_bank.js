/**
 * 从 CS-Interview-Knowledge-Map 抽取面试题库 → 灌入 MySQL interview_question_bank
 * 用法：node scripts/extract_interview_bank.js
 */
require('dotenv').config({ path: require('path').join(__dirname, '..', '.env') });
const fs = require('fs');
const path = require('path');
const mysql = require('mysql2/promise');

const BASE = path.join(__dirname, '..', 'CS-Interview-Knowledge-Map-master', 'CS-Interview-Knowledge-Map-master');

const cfg = {
  host: process.env.MYSQL_HOST || '127.0.0.1',
  port: Number(process.env.MYSQL_PORT || 3306),
  user: process.env.MYSQL_USER || 'root',
  password: process.env.MYSQL_PASSWORD || '',
  database: process.env.MYSQL_DATABASE || 'coursedesign202312010708',
  charset: 'utf8mb4',
};

// 文件夹 -> 分类；Framework 下按文件名再细分
const CATEGORY = {
  'Algorithm': '算法', 'Network': '网络', 'Browser': '浏览器', 'JS': 'JavaScript',
  'DataStruct': '数据结构', 'Performance': '性能', 'Safety': '安全', 'Git': 'Git', 'MP': '小程序',
  'Career': '职业规划', 'Framework': '框架',
};
const FRAMEWORK_SUB = { framework: '框架', vue: 'Vue', react: 'React' };

// 难度按分类粗分
function difficulty(cat) {
  if (cat === '算法' || cat === '数据结构') return '困难';
  if (cat === '性能' || cat === '安全') return '中等';
  return '中等';
}

// 抽取单个中文 .md（#/##/### 标题作为题目；一级标题若有二级子标题则视为"章节"跳过）
function extractFromFile(file, category) {
  const text = fs.readFileSync(file, 'utf8');
  const lines = text.split(/\r?\n/);
  let inToc = false;
  const body = [];
  for (const line of lines) {
    if (/START doctoc/i.test(line)) { inToc = true; continue; }
    if (/END doctoc/i.test(line)) { inToc = false; continue; }
    if (inToc) continue;
    body.push(line.replace(/!\[[^\]]*\]\([^)]*\)/g, ''));
  }

  // 收集标题（只取 # 和 ##，忽略 ### 过细的片段）
  const headings = [];
  body.forEach((line, i) => {
    const m = line.match(/^(#{1,2})\s+(.*)/);
    if (m) headings.push({ level: m[1].length, title: m[2].trim(), line: i });
  });

  // 泛化标题（不是具体知识点，跳过）
  const GENERIC = new Set(['概念', '概述', '总结', '前言', '问题与展望', '面试题', '结语', '参考文献', '介绍', '基本概念']);

  const questions = [];
  for (let idx = 0; idx < headings.length; idx++) {
    const h = headings[idx];
    if (GENERIC.has(h.title)) continue;
    // 一级标题若有二级子标题，则作为章节跳过
    if (h.level === 1) {
      const hasChild2 = headings.some((x) => x.level >= 2 && x.line > h.line && (idx + 1 >= headings.length || x.line < headings[idx + 1].line));
      if (hasChild2) continue;
    }
    const endLine = idx + 1 < headings.length ? headings[idx + 1].line : body.length;
    const answer = body.slice(h.line + 1, endLine).join('\n').trim();
    if (answer.length < 10) continue;
    questions.push({ category, title: h.title, body: answer, section: category });
  }
  return questions;
}

(async () => {
  const conn = await mysql.createConnection(cfg);
  await conn.query(`CREATE TABLE IF NOT EXISTS interview_question_bank (
    id INT PRIMARY KEY AUTO_INCREMENT,
    category VARCHAR(50) NOT NULL,
    difficulty VARCHAR(20) DEFAULT '中等',
    question VARCHAR(500) NOT NULL,
    answer TEXT,
    tags VARCHAR(200),
    source VARCHAR(100) DEFAULT 'CS-Interview-Knowledge-Map'
  ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4`);
  await conn.query('DELETE FROM interview_question_bank');

  let total = 0;
  const dirs = fs.readdirSync(BASE);
  for (const d of dirs) {
    const full = path.join(BASE, d);
    if (!fs.statSync(full).isDirectory()) continue;
    const cat = CATEGORY[d];
    if (!cat) continue;

    const files = fs.readdirSync(full).filter((f) => f.endsWith('.md') && !/-en\.md$/.test(f) && !/-br\.md$/.test(f));
    for (const f of files) {
      const fileCat = d === 'Framework' ? (FRAMEWORK_SUB[f.replace('.md', '').replace('-zh', '')] || '框架') : cat;
      const qs = extractFromFile(path.join(full, f), fileCat);
      for (const q of qs) {
        if (!q.body || q.body.length < 10) continue; // 跳过过短的空壳
        await conn.query(
          'INSERT INTO interview_question_bank (category, difficulty, question, answer, tags) VALUES (?,?,?,?,?)',
          [q.category, difficulty(q.category), q.title, q.body.slice(0, 4000), q.section || q.category]
        );
        total++;
      }
    }
  }

  const [[{ n }]] = await conn.query('SELECT COUNT(*) AS n FROM interview_question_bank');
  console.log(`题库抽取完成，共 ${n} 题`);
  const [dist] = await conn.query('SELECT category, COUNT(*) AS c FROM interview_question_bank GROUP BY category ORDER BY c DESC');
  dist.forEach((r) => console.log(`  ${r.category}: ${r.c}`));
  await conn.end();
})().catch((e) => { console.error('抽取失败:', e.message); process.exit(1); });
