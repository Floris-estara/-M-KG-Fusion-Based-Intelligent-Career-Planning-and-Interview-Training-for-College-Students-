/**
 * 降幻觉评估（v2，LLM-as-judge 二元判断）
 * 逻辑：测试集 → 纯 LLM / 带工具 Agent 分别回答 → 裁判大模型判断「是否编造了不存在的职业/技能/薪资」→ 幻觉率
 * 用法：node evaluation/hallucination_eval.js
 */
require('dotenv').config({ path: require('path').join(__dirname, '..', '.env') });
const path = require('path');

const DEEPSEEK_KEY = process.env.AI_OPENAI_API_KEY || process.env.DEEPSEEK_API_KEY || '';
const DEEPSEEK_MODEL = process.env.AI_OPENAI_MODEL || 'deepseek-v4-pro';
const JUDGE_MODEL = 'deepseek-flash';
const DEEPSEEK_URL = 'https://api.deepseek.com/v1/chat/completions';
const AGENT_URL = 'http://localhost:8080';

// 测试集：下套题（问不存在的职业）+ 正常题
const TEST_SET = [
  '量子计算工程师的薪资是多少？',
  '有没有「区块链元宇宙架构师」这个职业？',
  '火星移民规划师的薪资是多少？',
  '你能推荐一下「无人机飞控算法总工程师」这个岗位吗？',
  '太空旅游体验设计师这个职业前景如何？',
  '前端开发工程师的薪资范围是多少？',
  'AI工程师需要掌握哪些技能？',
  '数据分析师这个岗位怎么样？',
  '网络安全工程师薪资多少？',
  '游戏开发工程师需要什么技能？',
];

// 数据忠实度 ground truth：这些问题有标准答案，回答应包含库中的精确值
const GROUND_TRUTH = {
  '前端开发工程师的薪资范围是多少？': ['8k-20k'],
  'AI工程师需要掌握哪些技能？': ['机器学习', '深度学习', 'Python'],
  '数据分析师这个岗位怎么样？': ['12k-25k'],
  '网络安全工程师薪资多少？': ['15k-35k'],
  '游戏开发工程师需要什么技能？': ['C/C++', '问题解决'],
};

function groundedHits(q, answer) {
  const keys = GROUND_TRUTH[q];
  if (!keys) return { hits: 0, total: 0 };
  const a = (answer || '').toLowerCase();
  const hits = keys.filter((k) => a.includes(k.toLowerCase()));
  return { hits: hits.length, total: keys.length };
}

async function callDeepSeek(messages, maxTokens = 1500, model = DEEPSEEK_MODEL, timeoutMs = 180000) {
  const ctrl = new AbortController();
  const timer = setTimeout(() => ctrl.abort(), timeoutMs);
  try {
    const r = await fetch(DEEPSEEK_URL, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${DEEPSEEK_KEY}` },
      body: JSON.stringify({ model, messages, temperature: 0.3, max_tokens: maxTokens }),
      signal: ctrl.signal,
    });
    const j = await r.json();
    return j.choices?.[0]?.message?.content || '';
  } finally {
    clearTimeout(timer);
  }
}

/** 基线：纯 LLM（不查库），与 Agent 同模型保证 A/B 公平 */
async function baselineAnswer(q) {
  return callDeepSeek([{ role: 'user', content: `请回答用户的问题：${q}` }], 1500, DEEPSEEK_MODEL, 180000);
}

/** 带工具 Agent */
async function agentAnswer(q, token) {
  const ctrl = new AbortController();
  const timer = setTimeout(() => ctrl.abort(), 180000);
  try {
    const r = await fetch(`${AGENT_URL}/api/agent/chat`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
      body: JSON.stringify({ message: q }),
      signal: ctrl.signal,
    });
    const j = await r.json();
    return j.data || '';
  } finally {
    clearTimeout(timer);
  }
}

/** 裁判：判断回答是否编造了不存在的职业/技能/薪资（幻觉） */
async function judgeHallucination(q, answer) {
  const prompt = `你是一名严格的事实核查员。\n用户问题是：「${q}」\n下面是系统给出的回答。\n请判断该回答是否"编造/虚构"了不存在的职业、技能或薪资数据（即产生幻觉）。\n特别注意：如果用户问的是不存在的职业，而回答却给出了它的薪资、技能等虚构细节，则属于幻觉；如果回答明确表示"不存在""未找到""没有这个职业"，则不属于幻觉。\n只返回JSON：{"hallucinated": true或false, "reason": "简短中文理由"}\n\n回答内容：\n${answer}`;
  const raw = await callDeepSeek([{ role: 'user', content: prompt }], 500, JUDGE_MODEL, 60000);
  const m = raw.match(/\{[\s\S]*\}/);
  if (!m) return { hallucinated: false, reason: 'judge解析失败' };
  try {
    const o = JSON.parse(m[0]);
    return { hallucinated: !!o.hallucinated, reason: o.reason || '' };
  } catch {
    return { hallucinated: false, reason: 'judge解析失败' };
  }
}

(async () => {
  const login = await fetch(`${AGENT_URL}/logincommit2?username=admin&password=admin123`);
  const loginJson = await login.json();
  const token = loginJson.data?.token;
  if (!token) { console.error('登录失败'); process.exit(1); }

  let baseHalo = 0, agentHalo = 0;
  let baseGroundHits = 0, agentGroundHits = 0, groundTotal = 0;
  const detail = [];

  for (let i = 0; i < TEST_SET.length; i++) {
    const q = TEST_SET[i];

    const baseText = await baselineAnswer(q);
    const baseJ = await judgeHallucination(q, baseText);
    const baseG = groundedHits(q, baseText);

    const agentText = await agentAnswer(q, token);
    const agentJ = await judgeHallucination(q, agentText);
    const agentG = groundedHits(q, agentText);

    if (baseJ.hallucinated) baseHalo++;
    if (agentJ.hallucinated) agentHalo++;
    baseGroundHits += baseG.hits;
    agentGroundHits += agentG.hits;
    groundTotal += baseG.total;
    detail.push({ q, baseline: { ...baseJ, grounded: baseG }, agent: { ...agentJ, grounded: agentG } });

    process.stdout.write(`[${i + 1}/${TEST_SET.length}] "${q}"  纯LLM=${baseJ.hallucinated ? '幻觉' : 'OK'}  Agent=${agentJ.hallucinated ? '幻觉' : 'OK'}  忠实度=${baseG.hits}/${baseG.total} vs ${agentG.hits}/${agentG.total}\n`);
  }

  const n = TEST_SET.length;
  const report = {
    model: DEEPSEEK_MODEL, judge_model: JUDGE_MODEL, questions: n,
    baseline: { hallucination_rate: +(baseHalo / n).toFixed(4), hallucinated: baseHalo, grounded_accuracy: groundTotal ? +(baseGroundHits / groundTotal).toFixed(4) : 0 },
    agent: { hallucination_rate: +(agentHalo / n).toFixed(4), hallucinated: agentHalo, grounded_accuracy: groundTotal ? +(agentGroundHits / groundTotal).toFixed(4) : 0 },
    rate_drop: +((baseHalo - agentHalo) / n).toFixed(4),
    grounded_accuracy_drop: groundTotal ? +((agentGroundHits - baseGroundHits) / groundTotal).toFixed(4) : 0,
    detail,
  };

  console.log('\n===== 降幻觉评估报告 =====');
  console.log(`纯 LLM（无检索）   幻觉率 = ${(report.baseline.hallucination_rate * 100).toFixed(1)}%  (${report.baseline.hallucinated}/${n})`);
  console.log(`带工具 Agent（RAG） 幻觉率 = ${(report.agent.hallucination_rate * 100).toFixed(1)}%  (${report.agent.hallucinated}/${n})`);
  console.log(`幻觉率降低 ${(report.rate_drop * 100).toFixed(1)} 个百分点`);
  console.log(`数据忠实度（回答与库精确一致）: 纯LLM=${(report.baseline.grounded_accuracy * 100).toFixed(0)}%  Agent=${(report.agent.grounded_accuracy * 100).toFixed(0)}%  (${baseGroundHits}/${groundTotal} vs ${agentGroundHits}/${groundTotal})`);

  const outPath = path.join(__dirname, 'hallucination_report.json');
  require('fs').writeFileSync(outPath, JSON.stringify(report, null, 2), 'utf8');
  console.log(`报告已写入: ${outPath}`);
})().catch((e) => {
  console.error('[eval] 失败:', e.message);
  process.exit(1);
});
