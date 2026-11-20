require('dotenv').config();
const neo4j = require('neo4j-driver');

const URI = process.env.NEO4J_URI || 'bolt://localhost:7687';
const USER = process.env.NEO4J_USER || 'neo4j';
const PASSWORD = process.env.NEO4J_PASSWORD || 'neo4j123456';

const CAREER_CANDIDATES = [
  { careerName: 'Java开发工程师', aliases: ['Java', '后端开发工程师'], jobKeywords: ['Java'] },
  { careerName: '前端开发工程师', aliases: ['前端开发', 'Web前端开发'], jobKeywords: ['前端开发'] },
  { careerName: '测试工程师', aliases: ['软件测试', '硬件测试'], jobKeywords: ['测试工程师', '软件测试', '硬件测试'] },
  { careerName: '实施工程师', aliases: ['实施顾问'], jobKeywords: ['实施工程师'] },
  { careerName: '技术支持工程师', aliases: ['技术支持'], jobKeywords: ['技术支持工程师'] }
];

async function main() {
  const driver = neo4j.driver(URI, neo4j.auth.basic(USER, PASSWORD));
  await driver.verifyConnectivity();
  const session = driver.session({ defaultAccessMode: neo4j.session.WRITE });

  try {
    const maxRes = await session.run('MATCH (c:Career) RETURN coalesce(max(c.id), 0) AS maxId');
    let nextId = Number(maxRes.records[0].get('maxId')) + 1;

    const jobsRes = await session.run('MATCH (j:Job) RETURN j.code AS code, j.name AS name ORDER BY j.name');
    const jobs = jobsRes.records.map(r => ({ code: r.get('code'), name: r.get('name') }));

    let added = 0;
    let linked = 0;

    for (const item of CAREER_CANDIDATES) {
      const existsRes = await session.run('MATCH (c:Career {name: $name}) RETURN c.id AS id LIMIT 1', { name: item.careerName });
      let careerId;

      if (existsRes.records.length > 0) {
        careerId = Number(existsRes.records[0].get('id'));
      } else {
        careerId = nextId++;
        await session.run(
          `CREATE (c:Career {id: $id})
           SET c.name = $name,
               c.displayName = $name,
               c.source = 'job-derived-career',
               c.aliases = $aliases`,
          { id: careerId, name: item.careerName, aliases: item.aliases }
        );
        added++;
      }

      const matchedJob = jobs.find(job => item.jobKeywords.some(keyword => String(job.name || '').includes(keyword)));
      if (matchedJob) {
        await session.run(
          `MATCH (c:Career {id: $careerId}), (j:Job {code: $jobCode})
           MERGE (c)-[r:ALIGNS_WITH]->(j)
           SET r.score = 100,
               r.by = $by,
               c.mappedJobCode = $jobCode,
               c.mappedJobName = $jobName`,
          { careerId, jobCode: matchedJob.code, jobName: matchedJob.name, by: `seed:${item.jobKeywords[0]}` }
        );
        linked++;
      }
    }

    console.log('Career 增量扩充完成 ✅');
    console.log(`新增 Career 数量: ${added}`);
    console.log(`建立 Career -> Job 桥接数量: ${linked}`);
  } finally {
    await session.close();
    await driver.close();
  }
}

main().catch(error => {
  console.error('Career 增量扩充失败 ❌', error.message);
  process.exit(1);
});
