/**
 * 召回 A/B 评估：纯向量检索 vs 混合检索（向量+BM25）
 * 用法：node vector/eval_hybrid.js [k]
 */
const path = require('path');
const { QdrantClient } = require('@qdrant/js-client-rest');
const { loadDocs, buildBM25, bm25Search, denseSearch, hybridSearch } = require('./hybrid');

const QDRANT_URL = process.env.QDRANT_URL || 'http://localhost:6333';
const COLLECTION = 'career_kb';

// 更完整的标注集（含近义/同类相关文档）
const TEST_SET = [
  { q: '我想做网页前端开发', rel: [
    { type: 'career', name: '前端开发工程师' }, { type: 'career', name: '全栈开发工程师' },
    { type: 'skill', name: 'Vue.js' }, { type: 'skill', name: 'JavaScript' }, { type: 'skill', name: 'HTML/CSS' },
    { type: 'skill', name: 'React' }, { type: 'skill', name: 'TypeScript' }, { type: 'skill', name: '小程序' },
  ]},
  { q: 'Java后端服务端开发', rel: [
    { type: 'career', name: '后端开发工程师' }, { type: 'career', name: 'Java开发工程师' }, { type: 'career', name: '全栈开发工程师' },
    { type: 'skill', name: 'Java' }, { type: 'skill', name: 'Spring Boot' }, { type: 'skill', name: 'Spring' },
    { type: 'skill', name: 'MyBatis' }, { type: 'skill', name: 'MySQL' }, { type: 'skill', name: 'Redis' }, { type: 'skill', name: 'Dubbo' },
  ]},
  { q: '人工智能和机器学习', rel: [
    { type: 'career', name: '大模型算法工程师' }, { type: 'career', name: '算法工程师' }, { type: 'career', name: '机器学习工程师' },
    { type: 'skill', name: '机器学习' }, { type: 'skill', name: '深度学习' }, { type: 'skill', name: 'Python' },
    { type: 'skill', name: 'NLP' }, { type: 'skill', name: '大模型' }, { type: 'skill', name: 'PyTorch' },
  ]},
  { q: '数据分析相关工作', rel: [
    { type: 'career', name: '数据分析师' }, { type: 'career', name: '数据挖掘工程师' },
    { type: 'skill', name: '数据分析' }, { type: 'skill', name: '数据可视化' }, { type: 'skill', name: '数据挖掘' },
    { type: 'skill', name: 'Python' }, { type: 'skill', name: 'SQL' },
  ]},
  { q: '数据库相关岗位', rel: [
    { type: 'career', name: 'DBA' }, { type: 'career', name: '数据仓库工程师' },
    { type: 'skill', name: 'MySQL' }, { type: 'skill', name: 'Redis' }, { type: 'skill', name: 'Oracle' },
    { type: 'skill', name: 'SQL' }, { type: 'skill', name: 'PostgreSQL' }, { type: 'skill', name: 'MongoDB' },
    { type: 'skill', name: 'Elasticsearch' }, { type: 'skill', name: 'TiDB' },
  ]},
  { q: '服务器运维部署', rel: [
    { type: 'career', name: '运维工程师' }, { type: 'career', name: '运维开发工程师' },
    { type: 'skill', name: 'Docker' }, { type: 'skill', name: 'Linux' }, { type: 'skill', name: 'Kubernetes' },
    { type: 'skill', name: 'Nginx' }, { type: 'skill', name: 'CI/CD' }, { type: 'skill', name: 'Jenkins' },
  ]},
  { q: '软件测试质量保障', rel: [
    { type: 'career', name: '测试工程师' }, { type: 'career', name: '测试开发工程师' },
    { type: 'skill', name: '自动化测试' }, { type: 'skill', name: '功能测试' }, { type: 'skill', name: '接口测试' },
    { type: 'skill', name: '性能测试' }, { type: 'skill', name: 'JMeter' }, { type: 'skill', name: '测试用例' },
  ]},
  { q: '网络安全防护', rel: [
    { type: 'career', name: '网络安全工程师' },
    { type: 'skill', name: '网络安全' }, { type: 'skill', name: '渗透测试' }, { type: 'skill', name: '信息安全' }, { type: 'skill', name: '攻防' },
  ]},
  { q: '嵌入式系统开发', rel: [
    { type: 'skill', name: '嵌入式' }, { type: 'skill', name: '单片机' }, { type: 'skill', name: 'FPGA' }, { type: 'skill', name: 'C/C++' },
  ]},
  { q: '游戏开发岗位', rel: [
    { type: 'career', name: '游戏开发工程师' },
    { type: 'skill', name: 'Cocos' }, { type: 'skill', name: 'Unity' }, { type: 'skill', name: 'Unreal' }, { type: 'skill', name: '游戏开发' },
  ]},
  { q: '区块链开发方向', rel: [
    { type: 'career', name: '区块链工程师' },
    { type: 'skill', name: '区块链' }, { type: 'skill', name: '智能合约' }, { type: 'skill', name: 'Solidity' },
  ]},
  { q: '项目管理方向', rel: [
    { type: 'career', name: '项目经理' },
    { type: 'skill', name: '需求分析' }, { type: 'skill', name: '项目管理' }, { type: 'skill', name: '沟通能力' },
  ]},
  { q: '后端开发工程师的晋升方向', rel: [
    { type: 'career', name: '后端开发工程师' }, { type: 'career', name: '架构师' }, { type: 'career', name: '全栈开发工程师' },
  ]},
  { q: '数据分析师可以转什么岗位', rel: [
    { type: 'career', name: '数据分析师' }, { type: 'career', name: '数据挖掘工程师' }, { type: 'career', name: '算法工程师' },
  ]},
  { q: '前端开发工程师的晋升方向', rel: [
    { type: 'career', name: '前端开发工程师' }, { type: 'career', name: '全栈开发工程师' },
  ]},
];

const key = (r) => `${r.type}:${r.name}`;

function metrics(retrieved, relSet, k) {
  const hitKeys = retrieved.slice(0, k).map(key);
  const relHit = hitKeys.filter((hk) => relSet.has(hk)).length;
  const recall = relHit / relSet.size;
  const hit = relHit > 0 ? 1 : 0;
  let firstRank = 0;
  for (let i = 0; i < hitKeys.length; i++) { if (relSet.has(hitKeys[i])) { firstRank = i + 1; break; } }
  const mrr = firstRank ? 1 / firstRank : 0;
  return { recall, hit, mrr };
}

(async () => {
  const k = Number(process.argv[2] || 5);
  const docs = await loadDocs();
  const docById = new Map(docs.map((d) => [d.id, d]));
  const bmIndex = buildBM25(docs);
  const client = new QdrantClient({ url: QDRANT_URL });

  let dRecall = 0, dHit = 0, dMrr = 0;
  let hRecall = 0, hHit = 0, hMrr = 0;
  let gRecall = 0, gHit = 0, gMrr = 0;
  const detail = [];

  for (const item of TEST_SET) {
    const relSet = new Set(item.rel.map(key));

    // 纯向量
    const dense = await denseSearch(client, item.q, k);
    const denseDocs = dense.map((r) => docById.get(r.docId)).filter(Boolean);

    // 混合（向量+BM25）
    const hybrid = await hybridSearch(item.q, k);

    // 混合 + 图谱召回
    const graphHybrid = await hybridSearch(item.q, k, { useGraph: true });

    const dm = metrics(denseDocs, relSet, k);
    const hm = metrics(hybrid, relSet, k);
    const gm = metrics(graphHybrid, relSet, k);
    dRecall += dm.recall; dHit += dm.hit; dMrr += dm.mrr;
    hRecall += hm.recall; hHit += hm.hit; hMrr += hm.mrr;
    gRecall += gm.recall; gHit += gm.hit; gMrr += gm.mrr;
    detail.push({ q: item.q, dense: dm, hybrid: hm, graph: gm });
    process.stdout.write(`[${item.q}]  向量=${dm.recall.toFixed(2)}  混合=${hm.recall.toFixed(2)}  混合+图谱=${gm.recall.toFixed(2)}\n`);
  }

  const n = TEST_SET.length;
  const report = {
    k, queries: n,
    dense: { recall_at_k: +(dRecall / n).toFixed(4), hit_at_k: +(dHit / n).toFixed(4), mrr: +(dMrr / n).toFixed(4) },
    hybrid: { recall_at_k: +(hRecall / n).toFixed(4), hit_at_k: +(hHit / n).toFixed(4), mrr: +(hMrr / n).toFixed(4) },
    graph_hybrid: { recall_at_k: +(gRecall / n).toFixed(4), hit_at_k: +(gHit / n).toFixed(4), mrr: +(gMrr / n).toFixed(4) },
    detail,
  };

  console.log('\n===== 召回 A/B/C 对比（k=' + k + '）=====');
  console.log(`纯向量检索         Recall@${k}=${(report.dense.recall_at_k * 100).toFixed(1)}%  Hit@${k}=${(report.dense.hit_at_k * 100).toFixed(1)}%  MRR=${report.dense.mrr.toFixed(3)}`);
  console.log(`混合检索(向量+BM25) Recall@${k}=${(report.hybrid.recall_at_k * 100).toFixed(1)}%  Hit@${k}=${(report.hybrid.hit_at_k * 100).toFixed(1)}%  MRR=${report.hybrid.mrr.toFixed(3)}`);
  console.log(`混合+图谱召回       Recall@${k}=${(report.graph_hybrid.recall_at_k * 100).toFixed(1)}%  Hit@${k}=${(report.graph_hybrid.hit_at_k * 100).toFixed(1)}%  MRR=${report.graph_hybrid.mrr.toFixed(3)}`);
  console.log(`图谱召回较混合检索 Recall 提升 ${((report.graph_hybrid.recall_at_k - report.hybrid.recall_at_k) * 100).toFixed(1)} 个百分点`);

  const outPath = path.join(__dirname, '..', 'evaluation', 'recall_hybrid_report.json');
  require('fs').writeFileSync(outPath, JSON.stringify(report, null, 2), 'utf8');
  console.log(`报告已写入: ${outPath}`);
})().catch((e) => { console.error('[eval] 失败:', e.message); process.exit(1); });
