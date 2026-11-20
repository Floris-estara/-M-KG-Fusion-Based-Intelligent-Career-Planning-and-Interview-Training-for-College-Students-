require('dotenv').config();
const neo4j = require('neo4j-driver');

const URI = process.env.NEO4J_URI || 'bolt://localhost:7687';
const USER = process.env.NEO4J_USER || 'neo4j';
const PASSWORD = process.env.NEO4J_PASSWORD || 'neo4j123456';

const RESET_PATHS = process.argv.includes('--reset-paths');

const CAREER_TAXONOMY = [
  { name: '前端开发工程师', aliases: ['前端', 'web前端', 'vue', 'react'], industry: 'IT/互联网' },
  { name: '后端开发工程师', aliases: ['后端', 'java', 'spring', '服务端'], industry: 'IT/互联网' },
  { name: '全栈开发工程师', aliases: ['全栈', 'full stack'], industry: 'IT/互联网' },
  { name: '测试工程师', aliases: ['测试', 'qa', '自动化测试'], industry: 'IT/互联网' },
  { name: '运维工程师', aliases: ['运维', 'devops', 'sre'], industry: 'IT/互联网' },
  { name: '数据分析师', aliases: ['数据分析', 'bi', '数据运营'], industry: 'IT/互联网' },
  { name: 'AI工程师', aliases: ['ai', '算法', '机器学习', '深度学习'], industry: 'IT/互联网' },
  { name: '数据工程师', aliases: ['数据开发', 'etl', '数仓'], industry: 'IT/互联网' },
  { name: '网络安全工程师', aliases: ['安全', '渗透', '信息安全'], industry: 'IT/互联网' },
  { name: 'UI/UX设计师', aliases: ['ui', 'ux', '交互设计', '视觉设计'], industry: '设计' },
  { name: '产品经理', aliases: ['产品经理', '产品专员', '产品运营'], industry: '产品/运营' },
  { name: '运营专员', aliases: ['运营', '内容运营', '用户运营'], industry: '产品/运营' },
  { name: '实施工程师', aliases: ['实施', '实施顾问'], industry: '实施/交付' },
  { name: '技术支持工程师', aliases: ['技术支持', '售前', '售后'], industry: '实施/交付' },
  { name: '项目经理', aliases: ['项目经理', 'pm'], industry: '管理' },
  { name: '市场营销专员', aliases: ['市场营销', '营销', '市场推广'], industry: '市场' },
  { name: '医学检验技师', aliases: ['医学检验', '检验技师'], industry: '医疗健康' },
  { name: '临床医生', aliases: ['医生', '临床'], industry: '医疗健康' },
  { name: '康复治疗师', aliases: ['康复', '理疗'], industry: '医疗健康' }
];

const VERTICAL_PATHS = [
  ['前端开发工程师', '全栈开发工程师'],
  ['后端开发工程师', '全栈开发工程师'],
  ['全栈开发工程师', '架构师'],
  ['测试工程师', '测试经理'],
  ['运维工程师', 'DevOps架构师'],
  ['数据工程师', '数据架构师'],
  ['数据分析师', '数据科学家'],
  ['AI工程师', '算法专家'],
  ['网络安全工程师', '安全架构师'],
  ['UI/UX设计师', '设计经理'],
  ['运营专员', '运营经理'],
  ['产品经理', '产品总监'],
  ['实施工程师', '项目经理'],
  ['技术支持工程师', '技术支持经理'],
  ['市场营销专员', '市场经理'],
  ['医学检验技师', '检验科主管'],
  ['康复治疗师', '康复科主管'],
  ['临床医生', '主治医师']
];

const SWITCH_PATHS = [
  ['前端开发工程师', '产品经理'],
  ['前端开发工程师', '测试工程师'],
  ['后端开发工程师', '运维工程师'],
  ['后端开发工程师', 'AI工程师'],
  ['后端开发工程师', '数据工程师'],
  ['测试工程师', '产品经理'],
  ['测试工程师', '运维工程师'],
  ['运维工程师', '后端开发工程师'],
  ['运维工程师', '技术支持工程师'],
  ['数据工程师', '数据分析师'],
  ['数据工程师', 'AI工程师'],
  ['数据分析师', 'AI工程师'],
  ['数据分析师', '产品经理'],
  ['UI/UX设计师', '产品经理'],
  ['UI/UX设计师', '前端开发工程师'],
  ['产品经理', '运营专员'],
  ['运营专员', '产品经理'],
  ['实施工程师', '技术支持工程师'],
  ['实施工程师', '项目经理'],
  ['技术支持工程师', '实施工程师'],
  ['技术支持工程师', '产品经理'],
  ['市场营销专员', '运营专员'],
  ['市场营销专员', '产品经理'],
  ['医学检验技师', '临床医生'],
  ['医学检验技师', '医学影像诊断医师'],
  ['康复治疗师', '临床医生'],
  ['临床医生', '康复治疗师']
];

function normalize(text) {
  return String(text || '').toLowerCase().replace(/\s+/g, '');
}

function scoreCareerJob(career, jobName) {
  const name = normalize(jobName);
  const main = normalize(career.name);
  let score = 0;

  if (name.includes(main)) score += 60;
  for (const alias of career.aliases || []) {
    if (name.includes(normalize(alias))) score += 25;
  }

  return Math.min(100, score);
}

async function ensureCareerNode(session, name, industry, nextIdRef) {
  const exists = await session.run(
    'MATCH (c:Career {name: $name}) RETURN c.id AS id LIMIT 1',
    { name }
  );
  if (exists.records.length > 0) {
    const idVal = exists.records[0].get('id');
    return Number(idVal && typeof idVal.toNumber === 'function' ? idVal.toNumber() : idVal);
  }

  const id = nextIdRef.value++;
  await session.run(
    `CREATE (c:Career {id: $id})
     SET c.name = $name,
         c.displayName = $name,
         c.industry = $industry,
         c.source = 'job-sync-standard'`,
    { id, name, industry }
  );
  return id;
}

async function main() {
  const driver = neo4j.driver(URI, neo4j.auth.basic(USER, PASSWORD));
  await driver.verifyConnectivity();
  const session = driver.session({ defaultAccessMode: neo4j.session.WRITE });

  try {
    const maxRes = await session.run('MATCH (c:Career) RETURN coalesce(max(c.id), 0) AS maxId');
    const maxIdVal = maxRes.records[0].get('maxId');
    const nextIdRef = {
      value: Number(maxIdVal && typeof maxIdVal.toNumber === 'function' ? maxIdVal.toNumber() : maxIdVal) + 1
    };

    const jobsRes = await session.run('MATCH (j:Job) RETURN j.code AS code, j.name AS name');
    const jobs = jobsRes.records.map(r => ({
      code: String(r.get('code') || ''),
      name: String(r.get('name') || '')
    }));

    let createdCareer = 0;
    let alignEdges = 0;

    for (const c of CAREER_TAXONOMY) {
      const before = await session.run('MATCH (n:Career {name: $name}) RETURN count(n) AS n', { name: c.name });
      const beforeN = Number(before.records[0].get('n').toNumber());
      await ensureCareerNode(session, c.name, c.industry, nextIdRef);
      if (beforeN === 0) createdCareer++;

      const matched = jobs
        .map(j => ({ ...j, score: scoreCareerJob(c, j.name) }))
        .filter(j => j.score >= 45)
        .sort((a, b) => b.score - a.score)
        .slice(0, 6);

      for (const m of matched) {
        await session.run(
          `MATCH (career:Career {name: $careerName}), (job:Job {code: $jobCode})
           MERGE (career)-[r:ALIGNS_WITH]->(job)
           SET r.score = $score,
               r.by = 'job-sync-taxonomy'`,
          { careerName: c.name, jobCode: m.code, score: m.score }
        );
        alignEdges++;
      }
    }

    if (RESET_PATHS) {
      await session.run('MATCH (:Career)-[r:NEXT_ROLE|CAN_SWITCH_TO]->(:Career) DELETE r');
    }

    for (const [from, to] of VERTICAL_PATHS) {
      await ensureCareerNode(session, from, '通用', nextIdRef);
      await ensureCareerNode(session, to, '通用', nextIdRef);
      await session.run(
        `MATCH (a:Career {name: $from}), (b:Career {name: $to})
         MERGE (a)-[r:NEXT_ROLE]->(b)
         SET r.reason = 'vertical-growth',
             r.weight = 90`,
        { from, to }
      );
    }

    for (const [from, to] of SWITCH_PATHS) {
      await ensureCareerNode(session, from, '通用', nextIdRef);
      await ensureCareerNode(session, to, '通用', nextIdRef);
      await session.run(
        `MATCH (a:Career {name: $from}), (b:Career {name: $to})
         MERGE (a)-[r:CAN_SWITCH_TO]->(b)
         SET r.reason = 'skill-overlap-transfer',
             r.weight = 75`,
        { from, to }
      );
    }

    const countRes = await session.run(
      `MATCH (c:Career) RETURN count(c) AS careerCount
       UNION ALL
       MATCH (:Career)-[r:ALIGNS_WITH]->(:Job) RETURN count(r) AS careerCount
       UNION ALL
       MATCH (:Career)-[r:NEXT_ROLE]->(:Career) RETURN count(r) AS careerCount
       UNION ALL
       MATCH (:Career)-[r:CAN_SWITCH_TO]->(:Career) RETURN count(r) AS careerCount`
    );

    const [careerCount, alignsCount, nextCount, switchCount] = countRes.records.map(r => {
      const v = r.get('careerCount');
      return Number(v && typeof v.toNumber === 'function' ? v.toNumber() : v);
    });

    console.log('Career 同步完成 ✅');
    console.log(`新增标准 Career: ${createdCareer}`);
    console.log(`本次对齐 ALIGNS_WITH: ${alignEdges}`);
    console.log(
      JSON.stringify({
        careerCount,
        alignsCount,
        nextCount,
        switchCount
      })
    );
  } finally {
    await session.close();
    await driver.close();
  }
}

main().catch((error) => {
  console.error('Career 同步失败 ❌', error.message);
  process.exit(1);
});
