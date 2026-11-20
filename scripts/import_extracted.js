/**
 * 把 extracted/ 下的 careers/skills/career_skills 导入 MySQL（覆盖旧数据）
 * 用法：node scripts/import_extracted.js
 */
require('dotenv').config({ path: require('path').join(__dirname, '..', '.env') });
const fs = require('fs');
const path = require('path');
const mysql = require('mysql2/promise');

const DIR = path.join(__dirname, '..', 'extracted');

const cfg = {
  host: process.env.MYSQL_HOST || '127.0.0.1',
  port: Number(process.env.MYSQL_PORT || 3306),
  user: process.env.MYSQL_USER || 'root',
  password: process.env.MYSQL_PASSWORD || '',
  database: process.env.MYSQL_DATABASE || 'coursedesign202312010708',
  charset: 'utf8mb4',
};

function readCsv(name) {
  const txt = fs.readFileSync(path.join(DIR, name), 'utf8').replace(/^\uFEFF/, '');
  return txt.split(/\r?\n/).filter(Boolean).map((l) => l.split(','));
}

(async () => {
  const conn = await mysql.createConnection(cfg);

  // 清空（保留 resource 相关表）
  await conn.query('SET FOREIGN_KEY_CHECKS=0');
  await conn.query('DELETE FROM career_skills');
  await conn.query('DELETE FROM skills');
  await conn.query('DELETE FROM careers');
  await conn.query('ALTER TABLE careers AUTO_INCREMENT=1');
  await conn.query('ALTER TABLE skills AUTO_INCREMENT=1');
  await conn.query('ALTER TABLE career_skills AUTO_INCREMENT=1');

  const careers = readCsv('careers.csv');
  for (const r of careers.slice(1)) {
    const [id, name, industry, desc, salary, trend] = r;
    await conn.query(
      'INSERT INTO careers (id, career_name, industry, description, salary_range, demand_trend) VALUES (?,?,?,?,?,?)',
      [Number(id), name, industry, desc, salary, trend]
    );
  }

  const skills = readCsv('skills.csv');
  for (const r of skills.slice(1)) {
    const [id, name, type, cat, desc] = r;
    await conn.query(
      'INSERT INTO skills (id, skill_name, skill_type, category, description) VALUES (?,?,?,?,?)',
      [Number(id), name, type, cat, desc]
    );
  }

  const cs = readCsv('career_skills.csv');
  for (const r of cs.slice(1)) {
    const [cid, sid, imp, prof] = r;
    await conn.query(
      'INSERT INTO career_skills (career_id, skill_id, importance, required_proficiency) VALUES (?,?,?,?)',
      [Number(cid), Number(sid), Number(imp), prof]
    );
  }
  await conn.query('SET FOREIGN_KEY_CHECKS=1');

  const [[c]] = await conn.query('SELECT COUNT(*) AS n FROM careers');
  const [[s]] = await conn.query('SELECT COUNT(*) AS n FROM skills');
  const [[k]] = await conn.query('SELECT COUNT(*) AS n FROM career_skills');
  console.log(`导入完成：职业 ${c.n}、技能 ${s.n}、映射 ${k.n}`);
  await conn.end();
})().catch((e) => { console.error('导入失败:', e.message); process.exit(1); });
