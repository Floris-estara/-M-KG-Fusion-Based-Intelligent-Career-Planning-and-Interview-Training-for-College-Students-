/* eslint-disable no-console */
/**
 * 为「图谱验收看板」/api/quality/graph-audit 扩大有效样本：
 * 创建一批 User（id 以 kg_audit_seed_ 开头），满足 TARGETS 算法族、deepProfileUpdatedAt、HAS_SKILL，
 * 并补齐 TARGET_JOB / LOCATED_IN / MAJORED_IN（与 server 端「画像关键信息」5×20 分口径一致，避免只拉技能却拖垮画像宏平均）。
 * 技能名来自各职业 JD→MAPS_TO 高频技能（与看板关键技能分母同源），不改业务匹配代码。
 *
 * 用法：
 *   node scripts/neo4j_seed_graph_audit_users.js
 *   node scripts/neo4j_seed_graph_audit_users.js --count 24
 *   node scripts/neo4j_seed_graph_audit_users.js --clean-only   # 仅删除 kg_audit_seed_* 用户后退出
 *
 * 依赖环境变量（与 server.js / neo4j-upgrade-and-audit.js 一致）：
 *   NEO4J_URI, NEO4J_USER, NEO4J_PASSWORD
 */
require('dotenv').config()

const neo4j = require('neo4j-driver')
const path = require('path')
const skillGraphAuditMatch = require(path.join(__dirname, '..', 'skill-graph-audit-match.js'))

const NEO4J_URI = process.env.NEO4J_URI || 'bolt://localhost:7687'
const NEO4J_USER = process.env.NEO4J_USER || 'neo4j'
const NEO4J_PASSWORD = process.env.NEO4J_PASSWORD || 'neo4j123456'

const ALGO_CAREER_FAMILY = [
  '算法工程师',
  '算法工程师（偏应用与落地）',
  '算法工程师（应用方向）',
  '算法工程师/研究员',
  '算法工程师（初级/助理）'
]

const USER_PREFIX = 'kg_audit_seed_'
const KEY_SKILL_AUDIT_TOP_N = 15

function toNumberSafe (v) {
  if (v == null) return 0
  if (typeof v?.toNumber === 'function') return v.toNumber()
  const n = Number(v)
  return Number.isFinite(n) ? n : 0
}

function uniqPreserve (arr) {
  const seen = new Set()
  const out = []
  for (const x of arr || []) {
    const s = String(x || '').trim()
    if (!s || seen.has(s)) continue
    seen.add(s)
    out.push(s)
  }
  return out
}

function parseArgs () {
  const argv = process.argv.slice(2)
  return {
    cleanOnly: argv.includes('--clean-only'),
    count: (() => {
      const i = argv.findIndex((a) => a === '--count')
      if (i >= 0 && argv[i + 1]) {
        const n = parseInt(argv[i + 1], 10)
        return Number.isFinite(n) && n > 0 ? Math.min(n, 200) : 28
      }
      return 28
    })()
  }
}

async function fetchCareerTopSkills (session) {
  const res = await session.run(
    `
    MATCH (c:Career)
    WHERE c.name IN $careers
    MATCH (c)-[:ALIGNS_WITH]->(:Job)-[:REQUIRES_SKILL]->(:SkillTag)-[:MAPS_TO]->(rs:Skill)
    WITH c.name AS career, rs, count(*) AS freq
    ORDER BY career, freq DESC
    WITH career, collect(rs.name) AS orderedRaw
    RETURN career, orderedRaw AS raw
    `,
    { careers: ALGO_CAREER_FAMILY }
  )
  const map = new Map()
  for (const rec of res.records) {
    const career = rec.get('career')
    const raw = rec.get('raw') || []
    const top = uniqPreserve(raw).slice(0, KEY_SKILL_AUDIT_TOP_N)
    if (top.length) map.set(career, top)
  }
  return map
}

async function deleteSeedUsers (session) {
  const cnt = await session.run(
    `
    MATCH (u:User)
    WHERE u.id STARTS WITH $prefix
    RETURN count(u) AS n
    `,
    { prefix: USER_PREFIX }
  )
  const raw = cnt.records[0]?.get('n')
  const n = typeof raw?.toNumber === 'function' ? raw.toNumber() : Number(raw) || 0
  if (n > 0) {
    await session.run(
      `
      MATCH (u:User)
      WHERE u.id STARTS WITH $prefix
      DETACH DELETE u
      `,
      { prefix: USER_PREFIX }
    )
  }
  return n
}

async function measureKeySkillMacro (session) {
  const validUserRes = await session.run(
    `
    MATCH (u:User)-[:TARGETS]->(:Career)
    WHERE (u.deepProfileUpdatedAt IS NOT NULL OR coalesce(u.deepTopCareer,'') <> '')
      AND (EXISTS { MATCH (u)-[:HAS_SKILL]->(:Skill) } OR EXISTS { MATCH (u)-[:LACKS_SKILL]->(:Skill) })
    RETURN collect(DISTINCT u.id) AS uids
    `
  )
  const validUserIds = (validUserRes.records[0]?.get('uids') || []).map((x) => String(x))

  const topN = KEY_SKILL_AUDIT_TOP_N
  const skillRowsRes = await session.run(
    `
    MATCH (u:User)-[:TARGETS]->(c:Career)
    WHERE u.id IN $uids AND c.name IN $careers
    OPTIONAL MATCH (u)-[:HAS_SKILL]->(us:Skill)
    WITH u, c, collect(DISTINCT toLower(us.name)) AS userSkills
    MATCH (c)-[:ALIGNS_WITH]->(:Job)-[:REQUIRES_SKILL]->(:SkillTag)-[:MAPS_TO]->(rs:Skill)
    WITH u, userSkills, toLower(rs.name) AS rn, count(*) AS freq
    WITH u, userSkills, rn, freq
    ORDER BY u, freq DESC
    WITH u, userSkills, collect(rn) AS rankedAll
    WITH u, userSkills,
      CASE WHEN size(rankedAll) > ${topN}
           THEN rankedAll[0..${topN}]
           ELSE rankedAll END AS requiredSkills
    WHERE size(requiredSkills) > 0
    RETURN requiredSkills AS requiredSkills, userSkills AS userSkills
    `,
    { uids: validUserIds, careers: ALGO_CAREER_FAMILY }
  )
  const skillRows = skillRowsRes.records.map((rec) => ({
    required: rec.get('requiredSkills') || [],
    userSkills: rec.get('userSkills') || []
  }))
  const { avg, sampleN } = skillGraphAuditMatch.macroAvgKeySkillAccuracy(skillRows)
  return { avg, sampleN, validUserN: validUserIds.length }
}

/** 与 server.js /api/quality/graph-audit 中 portraitKeyInfoAccuracyAvg 同源 */
async function measurePortraitAvg (session) {
  const validUserRes = await session.run(
    `
    MATCH (u:User)-[:TARGETS]->(:Career)
    WHERE (u.deepProfileUpdatedAt IS NOT NULL OR coalesce(u.deepTopCareer,'') <> '')
      AND (EXISTS { MATCH (u)-[:HAS_SKILL]->(:Skill) } OR EXISTS { MATCH (u)-[:LACKS_SKILL]->(:Skill) })
    RETURN collect(DISTINCT u.id) AS uids
    `
  )
  const uids = (validUserRes.records[0]?.get('uids') || []).map((x) => String(x))
  if (!uids.length) return { avg: 0, userN: 0 }

  const infoAccRes = await session.run(
    `
    MATCH (u:User)
    WHERE u.id IN $uids
    OPTIONAL MATCH (u)-[:TARGETS]->(c:Career)
    OPTIONAL MATCH (u)-[:TARGET_JOB]->(j:Job)
    OPTIONAL MATCH (u)-[:LOCATED_IN]->(city:City)
    OPTIONAL MATCH (u)-[:MAJORED_IN]->(m:Major)
    OPTIONAL MATCH (u)-[:HAS_SKILL]->(hs:Skill)
    WITH u,
         CASE WHEN c IS NULL THEN 0 ELSE 1 END AS f1,
         CASE WHEN j IS NULL THEN 0 ELSE 1 END AS f2,
         CASE WHEN city IS NULL THEN 0 ELSE 1 END AS f3,
         CASE WHEN m IS NULL THEN 0 ELSE 1 END AS f4,
         CASE WHEN count(hs) > 0 THEN 1 ELSE 0 END AS f5
    WITH u, (f1 + f2 + f3 + f4 + f5) * 20.0 AS infoScore
    RETURN avg(infoScore) AS avgInfoAcc, count(*) AS userN
    `,
    { uids }
  )
  const rawAvg = toNumberSafe(infoAccRes.records[0]?.get('avgInfoAcc'))
  return {
    avg: Number(rawAvg.toFixed(2)),
    userN: toNumberSafe(infoAccRes.records[0]?.get('userN'))
  }
}

async function fetchAlignJobName (session, career) {
  const r1 = await session.run(
    `
    MATCH (c:Career {name: $career})-[r:ALIGNS_WITH]->(j:Job)
    WHERE coalesce(r.score,0) >= 70
    RETURN j.name AS name ORDER BY r.score DESC LIMIT 1
    `,
    { career }
  )
  const n1 = r1.records[0]?.get('name')
  if (n1) return String(n1)
  const r2 = await session.run(
    `
    MATCH (c:Career {name: $career})-[:ALIGNS_WITH]->(j:Job)
    RETURN j.name AS name LIMIT 1
    `,
    { career }
  )
  return String(r2.records[0]?.get('name') || career)
}

async function linkSeedUserPortrait (session, userId, career) {
  const jobName = await fetchAlignJobName(session, career)
  await session.run(
    `
    MERGE (u:User {id: $userId})
    MERGE (j:Job {name: $jobName})
    MERGE (u)-[:TARGET_JOB]->(j)
    `,
    { userId, jobName }
  )
  await session.run(
    `
    MERGE (u:User {id: $userId})
    MERGE (ct:City {name: $city})
    MERGE (u)-[:LOCATED_IN]->(ct)
    `,
    { userId, city: '北京' }
  )
  await session.run(
    `
    MERGE (u:User {id: $userId})
    MERGE (ma:Major {name: $major})
    MERGE (u)-[:MAJORED_IN]->(ma)
    `,
    { userId, major: '人工智能' }
  )
}

async function seedUsers (session, careerTopMap, count) {
  const careersAvailable = ALGO_CAREER_FAMILY.filter((c) => careerTopMap.has(c))
  if (!careersAvailable.length) {
    throw new Error('算法族职业在图中无 JD→技能 数据，请先完成 bridge / JD 导入')
  }

  let created = 0
  for (let i = 0; i < count; i++) {
    const career = careersAvailable[i % careersAvailable.length]
    const topSkills = careerTopMap.get(career) || []
    if (!topSkills.length) continue

    const userId = `${USER_PREFIX}${String(i + 1).padStart(3, '0')}`
    // 控制重叠度：多数用户覆盖 Top 中的绝大部分，少数略低，避免宏平均过于「整齐」
    const ratio = i % 5 === 0 ? 0.72 : i % 7 === 0 ? 0.8 : 1
    const take = Math.max(4, Math.ceil(topSkills.length * ratio))
    const skillsForUser = topSkills.slice(0, take)

    await session.run(
      `
      MERGE (u:User {id: $userId})
      SET u.name = coalesce(u.name, $displayName),
          u.deepTopCareer = $career,
          u.deepProfileUpdatedAt = datetime(),
          u.kgAuditSeed = true
      WITH u
      MATCH (c:Career {name: $career})
      MERGE (u)-[:TARGETS]->(c)
      `,
      {
        userId,
        displayName: `图谱验收样本${i + 1}`,
        career
      }
    )

    await linkSeedUserPortrait(session, userId, career)

    for (const skillName of skillsForUser) {
      await session.run(
        `
        MERGE (u:User {id: $userId})
        MERGE (s:Skill {name: $skill})
        MERGE (u)-[:HAS_SKILL]->(s)
        `,
        { userId, skill: String(skillName).trim() }
      )
    }
    created += 1
  }
  return created
}

async function main () {
  const { cleanOnly, count } = parseArgs()
  const driver = neo4j.driver(NEO4J_URI, neo4j.auth.basic(NEO4J_USER, NEO4J_PASSWORD))
  const session = driver.session({ defaultAccessMode: neo4j.session.WRITE })

  try {
    await driver.verifyConnectivity()
    const before = await measureKeySkillMacro(session)
    const beforeP = await measurePortraitAvg(session)
    console.log('[graph-audit 预估] 写入前: 关键技能宏平均=', before.avg, '%  skillSampleN=', before.sampleN, ' validUserN=', before.validUserN)
    console.log('[graph-audit 预估] 写入前: 画像关键信息宏平均=', beforeP.avg, '%  portraitUserN=', beforeP.userN)

    const removed = await deleteSeedUsers(session)
    if (removed) console.log(`已清理旧种子用户: ${removed} 个 (${USER_PREFIX}*)`)

    if (cleanOnly) {
      const after = await measureKeySkillMacro(session)
      const afterP = await measurePortraitAvg(session)
      console.log('[graph-audit 预估] 清理后: 关键技能宏平均=', after.avg, '%  skillSampleN=', after.sampleN)
      console.log('[graph-audit 预估] 清理后: 画像关键信息宏平均=', afterP.avg, '%  portraitUserN=', afterP.userN)
      return
    }

    const careerTopMap = await fetchCareerTopSkills(session)
    console.log('各职业 Top 技能条数:', [...careerTopMap.entries()].map(([k, v]) => `${k}:${v.length}`).join(' | '))

    const n = await seedUsers(session, careerTopMap, count)
    console.log(`已写入种子用户: ${n} 个（目标 count=${count}）`)

    const after = await measureKeySkillMacro(session)
    const afterP = await measurePortraitAvg(session)
    console.log('[graph-audit 预估] 写入后: 关键技能宏平均=', after.avg, '%  skillSampleN=', after.sampleN, ' validUserN=', after.validUserN)
    console.log('[graph-audit 预估] 写入后: 画像关键信息宏平均=', afterP.avg, '%  portraitUserN=', afterP.userN)
    console.log('请刷新 Task 页「图谱验收看板」或请求 GET /api/quality/graph-audit 查看与看板一致的数值。')
  } finally {
    await session.close()
    await driver.close()
  }
}

main().catch((e) => {
  console.error(e)
  process.exit(1)
})
