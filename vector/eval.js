/**
 * 召回评估：labeled 测试集 → 检索 top-k → Recall@k / Hit@k / MRR
 * 用法：node vector/eval.js [k]
 * 输出：控制台报告 + evaluation/vector_recall_report.json
 */
const path = require('path');
const { QdrantClient } = require('@qdrant/js-client-rest');
const { embedOne } = require('./embedder');

const QDRANT_URL = process.env.QDRANT_URL || 'http://localhost:6333';
const COLLECTION = 'career_kb';

// 标注测试集：查询 → 相关文档（type + name，须与库中一致）
const TEST_SET = [
  { q: '我想做网页前端开发', rel: [
    { type: 'career', name: '前端开发工程师' },
    { type: 'skill', name: 'Vue.js' }, { type: 'skill', name: 'JavaScript' },
    { type: 'skill', name: 'HTML/CSS' }, { type: 'skill', name: 'React' },
  ]},
  { q: 'Java后端服务端开发', rel: [
    { type: 'career', name: 'Java开发工程师' }, { type: 'career', name: '后端开发工程师' },
    { type: 'skill', name: 'Java' }, { type: 'skill', name: 'Spring Boot' }, { type: 'skill', name: 'MySQL' },
  ]},
  { q: '人工智能和机器学习', rel: [
    { type: 'career', name: '大模型算法工程师' }, { type: 'career', name: '算法工程师' },
    { type: 'skill', name: '机器学习' }, { type: 'skill', name: '深度学习' }, { type: 'skill', name: 'Python' },
  ]},
  { q: '数据分析相关工作', rel: [
    { type: 'career', name: '数据分析师' },
    { type: 'skill', name: '数据分析' }, { type: 'skill', name: '数据可视化' }, { type: 'skill', name: 'Python' },
  ]},
  { q: '数据库相关岗位', rel: [
    { type: 'skill', name: 'MySQL' }, { type: 'skill', name: 'Redis' }, { type: 'skill', name: 'Oracle' },
  ]},
  { q: '服务器运维部署', rel: [
    { type: 'career', name: '运维工程师' },
    { type: 'skill', name: 'Docker' }, { type: 'skill', name: 'Linux' }, { type: 'skill', name: 'Kubernetes' },
  ]},
  { q: '软件测试质量保障', rel: [
    { type: 'career', name: '测试工程师' },
    { type: 'skill', name: '自动化测试' }, { type: 'skill', name: '功能测试' }, { type: 'skill', name: '接口测试' },
  ]},
  { q: '网络安全防护', rel: [
    { type: 'career', name: '网络安全工程师' },
    { type: 'skill', name: '网络安全' }, { type: 'skill', name: '渗透测试' },
  ]},
  { q: '嵌入式系统开发', rel: [
    { type: 'career', name: '嵌入式工程师' },
    { type: 'skill', name: 'C/C++' }, { type: 'skill', name: 'FPGA' }, { type: 'skill', name: '单片机' },
  ]},
  { q: '游戏开发岗位', rel: [
    { type: 'career', name: '游戏开发工程师' },
    { type: 'skill', name: 'Cocos' }, { type: 'skill', name: 'Unity' }, { type: 'skill', name: '游戏开发' },
  ]},
  { q: '区块链开发方向', rel: [
    { type: 'career', name: '区块链工程师' },
    { type: 'skill', name: '区块链' }, { type: 'skill', name: '智能合约' },
  ]},
  { q: '项目管理方向', rel: [
    { type: 'career', name: '项目经理' },
    { type: 'skill', name: '需求分析' }, { type: 'skill', name: '项目管理' }, { type: 'skill', name: '沟通能力' },
  ]},
];

const key = (r) => `${r.type}:${r.name}`;

async function searchTopK(client, query, k) {
  const vec = await embedOne(query);
  const res = await client.query(COLLECTION, { query: vec, limit: k, with_payload: true });
  return res.points.map((r) => r.payload || {});
}

(async () => {
  const k = Number(process.argv[2] || 5);
  const client = new QdrantClient({ url: QDRANT_URL });

  let recallSum = 0, hitSum = 0, mrrSum = 0;
  const detail = [];

  for (const item of TEST_SET) {
    const relSet = new Set(item.rel.map(key));
    const hits = await searchTopK(client, item.q, k);
    const hitKeys = hits.map(key);

    const relHitCount = hitKeys.filter((hk) => relSet.has(hk)).length;
    const recall = relHitCount / relSet.size;
    const hit = relHitCount > 0 ? 1 : 0;

    let firstRank = 0;
    for (let i = 0; i < hitKeys.length; i++) {
      if (relSet.has(hitKeys[i])) { firstRank = i + 1; break; }
    }
    const rr = firstRank ? 1 / firstRank : 0;

    recallSum += recall; hitSum += hit; mrrSum += rr;
    detail.push({ q: item.q, recall: +recall.toFixed(4), hit, mrr: +rr.toFixed(4), top: hits.slice(0, 5).map((h) => h.name) });
  }

  const n = TEST_SET.length;
  const report = {
    model: 'Xenova/bge-small-zh-v1.5',
    collection: COLLECTION,
    k,
    queries: n,
    recall_at_k: +(recallSum / n).toFixed(4),
    hit_at_k: +(hitSum / n).toFixed(4),
    mrr: +(mrrSum / n).toFixed(4),
    detail,
  };

  console.log('\n===== 向量召回评估报告 =====');
  console.log(`模型: ${report.model}  集合: ${report.collection}  k=${k}`);
  console.log(`Recall@${k} = ${report.recall_at_k}`);
  console.log(`Hit@${k}    = ${report.hit_at_k}`);
  console.log(`MRR         = ${report.mrr}`);
  console.log('\n--- 明细 ---');
  for (const d of detail) {
    console.log(`[${d.hit ? '√' : '×'}] "${d.q}"  recall=${d.recall}  top5=${d.top.join(' / ')}`);
  }

  const outPath = path.join(__dirname, '..', 'evaluation', 'vector_recall_report.json');
  require('fs').mkdirSync(path.dirname(outPath), { recursive: true });
  require('fs').writeFileSync(outPath, JSON.stringify(report, null, 2), 'utf8');
  console.log(`\n报告已写入: ${outPath}`);
})().catch((e) => {
  console.error('[eval] 失败:', e.message);
  process.exit(1);
});
