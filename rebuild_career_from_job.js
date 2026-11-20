require('dotenv').config();
const neo4j = require('neo4j-driver');

const URI = process.env.NEO4J_URI || 'bolt://localhost:7687';
const USER = process.env.NEO4J_USER || 'neo4j';
const PASSWORD = process.env.NEO4J_PASSWORD || 'neo4j123456';

const CAREER_TO_STANDARD = {
  '前端开发工程师': '前端开发工程师',
  '后端开发工程师': '后端开发工程师',
  '全栈开发工程师': '全栈开发工程师',
  '数据分析师': '数据分析师',
  'AI工程师': 'AI工程师',
  'UI/UX设计师': 'UI/UX设计师',
  '产品经理': '产品经理',
  '测试工程师': '测试工程师',
  '运维工程师': '运维工程师',
  '网络安全工程师': '网络安全工程师',
  '项目经理': '项目经理',
  '数据科学家': '数据科学家',
  '架构师': '架构师',
  '市场营销专员': '市场营销专员',
  '技术支持工程师': '技术支持工程师',
  '实施顾问': '实施工程师',
  '科研人员': '科研人员',
  '临床医生': '临床医生',
  '口腔医生': '口腔医生',
  '药剂师': '药剂师',
  '医学检验技师': '医学检验技师',
  '医学影像诊断医师': '医学影像诊断医师',
  '康复治疗师': '康复治疗师'
};

const CAREER_TO_JOB_KEYWORDS = {
  '前端开发工程师': ['前端开发'],
  '后端开发工程师': ['Java'],
  '全栈开发工程师': ['Java', '前端开发'],
  '数据分析师': ['科研人员'],
  'AI工程师': ['科研人员'],
  'UI/UX设计师': ['前端开发'],
  '产品经理': ['技术支持工程师'],
  '测试工程师': ['测试工程师', '软件测试', '硬件测试'],
  '运维工程师': ['技术支持工程师'],
  '网络安全工程师': ['技术支持工程师'],
  '项目经理': ['实施工程师'],
  '数据科学家': ['科研人员'],
  '架构师': ['Java'],
  '市场营销专员': ['技术支持工程师'],
  '技术支持工程师': ['技术支持工程师'],
  '实施顾问': ['实施工程师'],
  '科研人员': ['科研人员'],
  '临床医生': ['科研人员'],
  '口腔医生': ['科研人员'],
  '药剂师': ['科研人员'],
  '医学检验技师': ['科研人员'],
  '医学影像诊断医师': ['科研人员'],
  '康复治疗师': ['科研人员']
};

function pickJob(careerName, jobs) {
  const keywords = CAREER_TO_JOB_KEYWORDS[careerName] || [];
  for (const keyword of keywords) {
    const match = jobs.find(job => String(job.name || '').includes(keyword));
    if (match) return { ...match, score: 100, by: `keyword:${keyword}` };
  }
  return null;
}

async function main() {
  const driver = neo4j.driver(URI, neo4j.auth.basic(USER, PASSWORD));
  await driver.verifyConnectivity();
  const session = driver.session({ defaultAccessMode: neo4j.session.WRITE });

  try {
    const careersRes = await session.run('MATCH (c:Career) RETURN c.id AS id, c.name AS name ORDER BY c.id');
    const jobsRes = await session.run('MATCH (j:Job) RETURN j.code AS code, j.name AS name ORDER BY j.name');
    const jobs = jobsRes.records.map(r => ({ code: r.get('code'), name: r.get('name') }));

    await session.run('MATCH ()-[r:ALIGNS_WITH]->(:Job) DELETE r');

    let renamed = 0;
    let bridged = 0;

    for (const record of careersRes.records) {
      const id = Number(record.get('id'));
      const oldName = String(record.get('name') || '').trim();
      const standardName = CAREER_TO_STANDARD[oldName] || oldName;
      const picked = pickJob(standardName, jobs);

      await session.run(
        `MATCH (c:Career {id: $id})
         SET c.oldName = coalesce(c.oldName, c.name),
             c.name = $standardName,
             c.displayName = $standardName,
             c.source = 'career-cleanup',
             c.aliases = CASE WHEN c.oldName IS NULL OR c.oldName = $standardName THEN c.aliases ELSE [$oldName] END`,
        { id, oldName, standardName }
      );
      if (oldName !== standardName) renamed++;

      if (picked) {
        await session.run(
          `MATCH (c:Career {id: $id}), (j:Job {code: $jobCode})
           MERGE (c)-[r:ALIGNS_WITH]->(j)
           SET r.score = $score,
               r.by = $by,
               c.mappedJobCode = $jobCode,
               c.mappedJobName = $jobName`,
          { id, jobCode: picked.code, jobName: picked.name, score: picked.score, by: picked.by }
        );
        bridged++;
      }
    }

    console.log('Career 清洗完成 ✅');
    console.log(`Career 总数: ${careersRes.records.length}`);
    console.log(`改名数量: ${renamed}`);
    console.log(`Career -> Job 一对一桥接数量: ${bridged}`);
  } finally {
    await session.close();
    await driver.close();
  }
}

main().catch(error => {
  console.error('Career 清洗失败 ❌', error.message);
  process.exit(1);
});
