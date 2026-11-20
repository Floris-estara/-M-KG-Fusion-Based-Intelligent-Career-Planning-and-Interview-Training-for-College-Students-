/**
 * 知识图谱查询侧：名称规范化 + Job/City/Major 解析（供 server.js 等复用）
 * 目标：减少仅靠 CONTAINS 的误命中，与 JD 建图写入的 searchTitle 对齐
 */

const PROVINCE_CAPITAL = {
  北京: "北京",
  上海: "上海",
  天津: "天津",
  重庆: "重庆",
  浙江: "杭州",
  浙江省: "杭州",
  江苏: "南京",
  江苏省: "南京",
  广东: "广州",
  广东省: "广州",
  山东: "济南",
  山东省: "济南",
  四川: "成都",
  四川省: "成都",
  湖北: "武汉",
  湖北省: "武汉",
  湖南: "长沙",
  湖南省: "长沙",
  河南: "郑州",
  河南省: "郑州",
  福建: "福州",
  福建省: "福州",
  安徽: "合肥",
  安徽省: "合肥",
  江西: "南昌",
  江西省: "南昌",
  陕西: "西安",
  陕西省: "西安",
  辽宁: "沈阳",
  辽宁省: "沈阳",
  吉林: "长春",
  吉林省: "长春",
  黑龙江: "哈尔滨",
  黑龙江省: "哈尔滨",
  河北: "石家庄",
  河北省: "石家庄",
  山西: "太原",
  山西省: "太原",
  云南: "昆明",
  云南省: "昆明",
  广西: "南宁",
  广西省: "南宁",
  广西壮族自治区: "南宁",
  海南: "海口",
  海南省: "海口",
  贵州: "贵阳",
  贵州省: "贵阳",
  甘肃: "兰州",
  甘肃省: "兰州",
  青海: "西宁",
  青海省: "西宁",
  宁夏: "银川",
  宁夏回族自治区: "银川",
  新疆: "乌鲁木齐",
  新疆维吾尔自治区: "乌鲁木齐",
  内蒙古: "呼和浩特",
  内蒙古自治区: "呼和浩特",
  西藏: "拉萨",
  西藏自治区: "拉萨",
};

function trim(s) {
  return String(s || "").trim();
}

/** 岗位：去噪声后缀，供 equals / searchTitle 对齐 */
function normalizeJobQuery(raw) {
  let t = trim(raw);
  if (!t) return "";
  t = t
    .replace(/[\[【(（].*?[)\]】）]/g, " ")
    .replace(
      /(急聘|诚聘|高薪|面议|五险一金|双休|带薪年假|弹性工作|股票期权|年底双薪|包吃住|应届生|校招|实习|可转正)/gi,
      " "
    )
    .replace(/\s+/g, " ")
    .trim();
  return t;
}

/** 与 build_jd22 写入的 searchTitle 规则保持一致（导入侧已 strip） */
function normalizeJobSearchTitle(jobName) {
  return normalizeJobQuery(jobName);
}

/** 专业：去常见后缀 */
function normalizeMajorQuery(raw) {
  let t = trim(raw);
  if (!t) return "";
  t = t
    .replace(/等相关专业|相关专业|及相关专业|等专业|专业背景/g, "")
    .replace(/、|,|，/g, "/")
    .replace(/\s+/g, "")
    .trim();
  return t;
}

/** 城市：用户输入可能的省 / 直辖市 → 图里常用的地级市节点（JD 地址解析多为市） */
function citySearchVariants(raw) {
  const t = trim(raw);
  if (!t) return [];
  const out = [];
  const push = (x) => {
    const v = trim(x);
    if (v && !out.includes(v)) out.push(v);
  };
  push(t);
  push(t.replace(/市$/u, "").replace(/省$/u, "").replace(/自治区$/u, "").replace(/特别行政区$/u, ""));
  if (PROVINCE_CAPITAL[t]) push(PROVINCE_CAPITAL[t]);
  const noSuffix = t.replace(/(省|市|自治区|特别行政区)$/u, "");
  if (noSuffix !== t && PROVINCE_CAPITAL[noSuffix]) push(PROVINCE_CAPITAL[noSuffix]);
  return out;
}

function pickBestJobMatch(userNorm, candidates) {
  const u = userNorm.toLowerCase();
  let best = candidates[0];
  let bestScore = -1;
  for (const c of candidates) {
    const n = String(c || "").toLowerCase();
    if (!n) continue;
    let s = 0;
    if (n === u) s += 1000;
    if (n.startsWith(u) || u.startsWith(n)) s += 400;
    if (n.includes(u) || u.includes(n)) s += 120;
    s -= Math.abs(n.length - u.length);
    if (s > bestScore) {
      bestScore = s;
      best = c;
    }
  }
  return best;
}

/**
 * 按优先级解析 Job.name（精确 → searchTitle → 前缀 → 最后才弱 CONTAINS）
 */
async function resolveTargetJobName(session, rawJob) {
  const job = normalizeJobQuery(rawJob);
  if (!job) return trim(rawJob);

  const run = async (cypher, params) => {
    const sessionRead = session;
    return sessionRead.run(cypher, params);
  };

  let r = await run(
    `MATCH (j:Job)
     WHERE toLower(trim(j.name)) = toLower($job)
     RETURN j.name AS job
     LIMIT 1`,
    { job }
  );
  if (r.records[0]) return r.records[0].get("job");

  r = await run(
    `MATCH (j:Job)
     WHERE j.searchTitle IS NOT NULL AND toLower(trim(j.searchTitle)) = toLower($job)
     RETURN j.name AS job
     LIMIT 1`,
    { job }
  );
  if (r.records[0]) return r.records[0].get("job");

  r = await run(
    `MATCH (j:Job)
     WHERE size($job) >= 2 AND (
       toLower(trim(j.name)) STARTS WITH toLower($job)
       OR toLower($job) STARTS WITH toLower(trim(j.name))
     )
     RETURN j.name AS job, size(j.name) AS slen
     ORDER BY slen ASC
     LIMIT 12`,
    { job }
  );
  if (r.records.length === 1) return r.records[0].get("job");
  if (r.records.length > 1) {
    const names = r.records.map((x) => x.get("job"));
    return pickBestJobMatch(job, names);
  }

  r = await run(
    `MATCH (j:Job)
     WHERE size($job) >= 3 AND (
       toLower(j.name) CONTAINS toLower($job)
       OR toLower($job) CONTAINS toLower(j.name)
     )
     RETURN j.name AS job, abs(size(j.name) - size($job)) AS diff, size(j.name) AS slen
     ORDER BY diff ASC, slen ASC
     LIMIT 8`,
    { job }
  );
  if (!r.records.length) return trim(rawJob);
  if (r.records.length === 1) return r.records[0].get("job");
  return pickBestJobMatch(
    job,
    r.records.map((x) => x.get("job"))
  );
}

async function resolveCityName(session, rawCity) {
  const variants = citySearchVariants(rawCity);
  for (const v of variants) {
    if (!v) continue;
    const r = await session.run(
      `MATCH (c:City {name: $v})
       RETURN c.name AS name
       LIMIT 1`,
      { v }
    );
    if (r.records[0]) return r.records[0].get("name");
  }
  const blob = trim(rawCity);
  if (blob.length >= 2) {
    const r2 = await session.run(
      `MATCH (c:City)
       WHERE toLower($blob) CONTAINS toLower(c.name)
          OR toLower(c.name) CONTAINS toLower($blob)
       RETURN c.name AS name
       ORDER BY size(c.name) DESC
       LIMIT 1`,
      { blob }
    );
    if (r2.records[0]) return r2.records[0].get("name");
  }
  return variants[0] || blob;
}

async function resolveMajorName(session, rawMajor) {
  const m = normalizeMajorQuery(rawMajor);
  if (!m) return trim(rawMajor);

  let r = await session.run(
    `MATCH (mj:Major)
     WHERE toLower(trim(mj.name)) = toLower($m)
     RETURN mj.name AS name
     LIMIT 1`,
    { m }
  );
  if (r.records[0]) return r.records[0].get("name");

  r = await session.run(
    `MATCH (mj:Major)
     WHERE toLower(mj.name) CONTAINS toLower($m)
        OR toLower($m) CONTAINS toLower(mj.name)
     RETURN mj.name AS name, abs(size(mj.name) - size($m)) AS diff
     ORDER BY diff ASC
     LIMIT 1`,
    { m }
  );
  if (r.records[0]) return r.records[0].get("name");
  return trim(rawMajor);
}

module.exports = {
  normalizeJobQuery,
  normalizeJobSearchTitle,
  normalizeMajorQuery,
  citySearchVariants,
  resolveTargetJobName,
  resolveCityName,
  resolveMajorName,
  pickBestJobMatch,
};
