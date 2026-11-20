/**
 * 为已有 Job 节点补写 searchTitle（与 neo4j_graph_utils 规则一致），便于 server 精确匹配。
 * 用法: npm run kg:backfill:job-title
 */
require('dotenv').config();
const neo4j = require('neo4j-driver');
const { normalizeJobSearchTitle } = require('../neo4j_graph_utils');

const URI = process.env.NEO4J_URI || 'bolt://localhost:7687';
const USER = process.env.NEO4J_USER || 'neo4j';
const PASSWORD = process.env.NEO4J_PASSWORD || 'neo4j123456';

(async () => {
  const driver = neo4j.driver(URI, neo4j.auth.basic(USER, PASSWORD));
  await driver.verifyConnectivity();
  const session = driver.session({ defaultAccessMode: neo4j.session.WRITE });
  try {
    const res = await session.run(`
      MATCH (j:Job)
      WHERE j.searchTitle IS NULL OR j.searchTitle = ''
      SET j.searchTitle = coalesce(j.name, j.displayName, '')
      RETURN count(j) AS n
    `);
    const n = res.records[0]?.get('n')?.toNumber?.() ?? res.records[0]?.get('n') ?? 0;
    console.log('已写入占位 searchTitle 条数:', n);

    const rows = await session.run(`MATCH (j:Job) RETURN j.code AS code, j.name AS name`);
    let u = 0;
    for (const rec of rows.records) {
      const name = rec.get('name');
      const st = normalizeJobSearchTitle(name);
      if (!st) continue;
      await session.run(
        `MATCH (j:Job {code: $code}) SET j.searchTitle = $searchTitle`,
        { code: rec.get('code'), searchTitle: st }
      );
      u++;
    }
    console.log('已规范化 searchTitle 条数:', u);
  } finally {
    await session.close();
    await driver.close();
  }
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
