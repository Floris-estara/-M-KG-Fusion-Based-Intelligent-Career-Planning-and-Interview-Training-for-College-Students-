require('dotenv').config();
const neo4j = require('neo4j-driver');

const URI = process.env.NEO4J_URI || 'bolt://localhost:7687';
const USER = process.env.NEO4J_USER || 'neo4j';
const PASSWORD = process.env.NEO4J_PASSWORD || 'neo4j123456';
const RESET = process.argv.includes('--reset');

const SKILL_CANONICAL_RULES = [
  { pattern: /^(js|javascript)$/i, target: 'JavaScript' },
  { pattern: /^(html\/css|html|css)$/i, target: 'HTML/CSS' },
  { pattern: /^(vue|vue\.js|vue2|vue3)$/i, target: 'Vue.js' },
  { pattern: /^react$/i, target: 'React' },
  { pattern: /^java$/i, target: 'Java' },
  { pattern: /spring\s*boot/i, target: 'Spring Boot' },
  { pattern: /^python$/i, target: 'Python' },
  { pattern: /^(mysql|sql\/数据库|数据库)$/i, target: 'MySQL' },
  { pattern: /^redis$/i, target: 'Redis' },
  { pattern: /^docker$/i, target: 'Docker' },
  { pattern: /^git$/i, target: 'Git' },
  { pattern: /^(c\/c\+\+|c\+\+|c)$/i, target: 'C/C++' },
  { pattern: /^(go|golang)$/i, target: 'Go' },
  { pattern: /android/i, target: 'Android' },
  { pattern: /^ios$/i, target: 'iOS' },
  { pattern: /自动化测试|功能测试|接口测试|测试/i, target: '自动化测试' },
  { pattern: /linux/i, target: 'Linux运维' },
  { pattern: /网络安全|信息安全/i, target: '网络安全' },
  { pattern: /数据分析/i, target: '数据分析' },
  { pattern: /机器学习|ml/i, target: '机器学习' },
  { pattern: /深度学习/i, target: '深度学习' },
  { pattern: /nlp|自然语言处理/i, target: '自然语言处理' },
  { pattern: /cv|计算机视觉/i, target: '计算机视觉' },
  { pattern: /oracle/i, target: 'Oracle' },
  { pattern: /node\.js|nodejs|node/i, target: 'Node.js' },
  { pattern: /pytorch/i, target: 'Pytorch' },
  { pattern: /tensorflow/i, target: 'Tensorflow' },
];

const ROLE_SYNONYM_GROUPS = [
  ['前端', 'web前端', 'h5', 'javascript', 'js', 'vue', 'react'],
  ['后端', 'java', 'spring', 'backend', '服务端', 'server', 'golang', 'go', 'php', '.net', 'c#', 'node', 'python'],
  ['全栈', 'fullstack', 'full stack'],
  ['测试', 'qa', '自动化测试', '测试开发'],
  ['运维', 'devops', 'sre', 'linux', '云平台'],
  ['产品', '产品经理', '产品运营'],
  ['运营', '用户运营', '内容运营', '增长'],
  ['实施', '交付', '实施顾问'],
  ['支持', '技术支持', '售前', '售后'],
  ['数据', '数据分析', 'bi', '数仓', 'etl'],
  ['算法', 'ai', '机器学习', '深度学习', 'nlp', '计算机视觉']
];

const CAREER_SKILL_FALLBACK = {
  '后端开发工程师': ['java', 'spring', 'mysql', 'redis', 'api', '服务端', '后端', 'sql', '数据库'],
  '全栈开发工程师': ['java', 'spring', 'javascript', 'vue', 'react', 'node', 'mysql'],
  '数据工程师': ['etl', 'sql', 'mysql', 'python', 'spark', 'hadoop', '数仓'],
  'AI工程师': ['机器学习', '深度学习', 'python', 'pytorch', 'tensorflow', '算法']
};

function canonicalSkill(name) {
  const text = String(name || '').trim();
  for (const rule of SKILL_CANONICAL_RULES) {
    if (rule.pattern.test(text)) return rule.target;
  }
  return text;
}

function normText(text) {
  return String(text || '')
    .toLowerCase()
    .replace(/工程师|专员|顾问|助理|经理|主管|总监|总经理|总裁|高级|中级|初级|资深|方向|岗位|代表|老师|讲师|研究员|实习生|管培生/g, '')
    .replace(/（.*?）|\(.*?\)|【.*?】|\[.*?\]/g, '')
    .replace(/开发|研发/g, '开发')
    .replace(/前端开发/g, '前端')
    .replace(/后端开发|java开发/g, '后端')
    .replace(/产品运营/g, '运营')
    .replace(/\s+/g, '')
    .trim();
}

function scoreCareerJob(careerName, jobName) {
  const c = normText(careerName);
  const j = normText(jobName);
  if (!c || !j) return 0;
  if (c === j) return 100;
  let score = 0;
  if (j.includes(c) || c.includes(j)) score += 60;

  const keywords = [
    '前端', 'web', 'h5', 'vue', 'react',
    '后端', 'java', 'spring', 'python', 'php', 'go', 'golang', 'node',
    '全栈',
    '测试', 'qa', '自动化',
    '运维', 'devops', 'sre', 'linux',
    '算法', 'ai', '机器学习', '深度学习', 'nlp', '视觉',
    '数据', '数仓', 'etl', 'bi', '分析',
    '产品', '运营',
    '实施', '交付', '支持', '售前', '售后',
    '项目', 'pm',
    '市场', '营销', '销售', '商务',
    '财务', '会计', '审计',
    '人力', 'hr',
    '医生', '临床', '口腔', '药', '护理', '检验', '影像', '康复'
  ];
  for (const keyword of keywords) {
    if (c.includes(keyword) && j.includes(keyword)) score += 15;
  }

  // 同义词组：职业名和岗位名命中同组词时加分（后端 <-> java/spring 等）
  for (const group of ROLE_SYNONYM_GROUPS) {
    const cHit = group.some((k) => c.includes(normText(k)));
    const jHit = group.some((k) => j.includes(normText(k)));
    if (cHit && jHit) score += 25;
  }

  const chars = new Set(c.split(''));
  for (const ch of chars) {
    if (j.includes(ch)) score += 2;
  }
  return score;
}

async function clearBridge(session) {
  await session.run(`MATCH ()-[r:MAPS_TO|ALIGNS_WITH]->() DELETE r`);
}

async function ensureCanonicalSkillNode(session, skillName) {
  await session.run(
    `MERGE (s:Skill {name: $name})
     SET s.displayName = coalesce(s.displayName, $name)`,
    { name: skillName }
  );
}

async function bridgeSkillTags(session) {
  const result = await session.run(`MATCH (s:SkillTag) RETURN s.name AS name ORDER BY s.name`);
  let count = 0;
  for (const record of result.records) {
    const skillTagName = record.get('name');
    const skillName = canonicalSkill(skillTagName);
    if (!skillName) continue;
    await ensureCanonicalSkillNode(session, skillName);
    await session.run(
      `MATCH (tag:SkillTag {name: $skillTagName}), (skill:Skill {name: $skillName})
       MERGE (tag)-[:MAPS_TO]->(skill)`,
      { skillTagName, skillName }
    );
    count++;
  }
  return count;
}

async function bridgeCareersToJobs(session) {
  const careersRes = await session.run(`MATCH (c:Career) RETURN c.name AS name ORDER BY c.name`);
  const jobsRes = await session.run(`MATCH (j:Job) RETURN j.code AS code, j.name AS name ORDER BY j.name`);
  const jobs = jobsRes.records.map(r => {
    const code = String(r.get('code') || '').trim();
    const name = String(r.get('name') || '').trim();
    return { code, name, norm: normText(name) };
  }).filter(j => j.code && j.name);

  let count = 0;
  for (const record of careersRes.records) {
    const careerName = record.get('name');
    const scored = [];
    for (const job of jobs) {
      // 小优化：归一化后完全无交集的，直接跳过（避免大量无意义打分）
      const cNorm = normText(careerName);
      if (cNorm && job.norm && !(job.norm.includes(cNorm) || cNorm.includes(job.norm))) {
        // 仍允许靠关键词命中，但至少要有一个共同字符（弱约束）
        let hasAnyChar = false;
        for (const ch of cNorm) {
          if (job.norm.includes(ch)) { hasAnyChar = true; break; }
        }
        if (!hasAnyChar) continue;
      }
      const score = scoreCareerJob(careerName, job.name);
      if (score >= 30) scored.push({ code: job.code, name: job.name, score });
    }

    // 每个职业最多对齐 N 个岗位，避免边爆炸
    scored.sort((a, b) => b.score - a.score);
    const top = scored.slice(0, 12);
    let picked = top;
    if (!picked.length && CAREER_SKILL_FALLBACK[careerName]) {
      const fallbackRes = await session.run(
        `MATCH (j:Job)-[:REQUIRES_SKILL]->(s:SkillTag)
         WHERE any(k IN $keywords WHERE toLower(coalesce(s.name, '')) CONTAINS toLower(k))
         WITH j, collect(DISTINCT s.name) AS tags,
              size([x IN collect(DISTINCT s.name) WHERE any(k IN $keywords WHERE toLower(x) CONTAINS toLower(k))]) AS hit
         WHERE hit > 0
         RETURN j.code AS code, j.name AS name, hit
         ORDER BY hit DESC, j.name
         LIMIT 12`,
        { keywords: CAREER_SKILL_FALLBACK[careerName] }
      );
      picked = fallbackRes.records.map((r) => ({
        code: String(r.get('code') || ''),
        name: String(r.get('name') || ''),
        score: Math.min(95, 45 + Number(r.get('hit') || 1) * 8)
      })).filter((x) => x.code && x.name);
    }

    if (!picked.length) continue;

    for (const m of picked) {
      await session.run(
        `MATCH (c:Career {name: $careerName}), (j:Job {code: $jobCode})
         MERGE (c)-[r:ALIGNS_WITH]->(j)
         SET r.score = $score,
             r.by = coalesce(r.by, 'bridge-heuristic')`,
        { careerName, jobCode: m.code, score: m.score }
      );
      count++;
    }
  }
  return count;
}

async function main() {
  const driver = neo4j.driver(URI, neo4j.auth.basic(USER, PASSWORD));
  await driver.verifyConnectivity();
  const session = driver.session({ defaultAccessMode: neo4j.session.WRITE });
  try {
    if (RESET) await clearBridge(session);
    const skillMapCount = await bridgeSkillTags(session);
    const careerJobCount = await bridgeCareersToJobs(session);
    await session.run(`
      MATCH (n)
      WHERE n:Skill OR n:SkillTag OR n:Career OR n:Job
      SET n.name = coalesce(n.name, n.displayName)
    `);
    console.log('图谱桥接完成 ✅');
    console.log(`SkillTag -> Skill 映射数: ${skillMapCount}`);
    console.log(`Career -> Job 映射数: ${careerJobCount}`);
  } finally {
    await session.close();
    await driver.close();
  }
}

main().catch(error => {
  console.error('图谱桥接失败 ❌', error.message);
  process.exit(1);
});
