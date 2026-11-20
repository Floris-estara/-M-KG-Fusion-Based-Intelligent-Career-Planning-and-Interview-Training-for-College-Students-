/* eslint-disable no-console */
const neo4j = require('neo4j-driver');

const uri = process.env.NEO4J_URI || 'bolt://localhost:7687';
const user = process.env.NEO4J_USER || 'neo4j';
const password = process.env.NEO4J_PASSWORD || 'neo4j123456';

const driver = neo4j.driver(uri, neo4j.auth.basic(user, password));

function rowObj(record) {
  return Object.fromEntries(record.keys.map((k) => [k, record.get(k)]));
}

async function main() {
  const s = driver.session({ defaultAccessMode: neo4j.session.READ });
  try {
    const run = async (cypher, params = {}) => {
      const r = await s.run(cypher, params);
      return r.records.map(rowObj);
    };

    const careersAlgo = await run(
      "MATCH (c:Career) WHERE c.name CONTAINS '算法' RETURN DISTINCT c.name AS name ORDER BY name LIMIT 25"
    );
    const jobsAlgo = await run(
      "MATCH (j:Job) WHERE j.name CONTAINS '算法' AND NOT j.name CONTAINS 'APP推广' RETURN DISTINCT j.name AS name ORDER BY name LIMIT 25"
    );
    const jobsSample = await run(
      "MATCH (j:Job) WHERE NOT j.name CONTAINS 'APP推广' RETURN DISTINCT j.name AS name ORDER BY name LIMIT 40"
    );
    const cities = await run(
      'MATCH (c:City) RETURN c.name AS name ORDER BY name LIMIT 25'
    );
    const users = await run(
      'MATCH (u:User) RETURN u.id AS id ORDER BY u.id LIMIT 20'
    );

    const alignTest = await run(
      "MATCH (c:Career)-[:ALIGNS_WITH]->(j:Job)-[:REQUIRES_SKILL]->(:SkillTag) WHERE c.name CONTAINS '算法' RETURN DISTINCT c.name AS career, j.name AS job ORDER BY career, job LIMIT 15"
    );

    const bestJob = await run(
      `MATCH (j:Job)-[rs:REQUIRES_SKILL]->(:SkillTag)
       WHERE NOT j.name CONTAINS 'APP推广'
       WITH j, count(rs) AS cnt
       RETURN j.name AS job, cnt
       ORDER BY cnt DESC
       LIMIT 12`
    );

    const citiesPick = await run(
      "MATCH (c:City) WHERE c.name IN ['长沙','深圳','北京','上海','杭州','广州','成都'] RETURN c.name AS name ORDER BY name"
    );

    const algoJobTags = await run(
      "MATCH (j:Job {name: '算法工程师'})-[:REQUIRES_SKILL]->(t:SkillTag) RETURN count(*) AS cnt"
    );

    const testEngTags = await run(
      "MATCH (j:Job {name: '测试工程师'})-[:REQUIRES_SKILL]->(t:SkillTag) RETURN count(*) AS cnt"
    );

    console.log(JSON.stringify({
      cities_pick: citiesPick.map((x) => x.name),
      job_算法工程师_skilltag_count: algoJobTags[0]?.cnt,
      job_测试工程师_skilltag_count: testEngTags[0]?.cnt,
      careers_algo: careersAlgo.map((x) => x.name),
      jobs_algo: jobsAlgo.map((x) => x.name),
      jobs_sample: jobsSample.map((x) => x.name),
      cities: cities.map((x) => x.name),
      users: users.map((x) => String(x.id)),
      career_job_align_algo: alignTest,
      jobs_by_skill_edge_count: bestJob
    }, null, 2));
  } finally {
    await s.close();
    await driver.close();
  }
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});
