/**
 * 混合检索：向量检索（Qdrant）+ 关键词检索（BM25）→ RRF 融合
 * 复用 MySQL 的 careers/skills/resource 作为文档集
 */
require('dotenv').config({ path: require('path').join(__dirname, '..', '.env') });
const { QdrantClient } = require('@qdrant/js-client-rest');
const { embedOne } = require('./embedder');
const { loadDocs, loadGraph, loadCareerPaths } = require('./docs');

const QDRANT_URL = process.env.QDRANT_URL || 'http://localhost:6333';
const COLLECTION = 'career_kb';

// ---------- 分词（英文/技术词 + 中文二元组） ----------
function tokenize(text) {
  const t = String(text || '').toLowerCase();
  const tokens = [];
  const en = t.match(/[a-z0-9][a-z0-9.+#\-]*/g) || [];
  for (const w of en) if (w.length >= 1) tokens.push(w);
  const zh = t.replace(/[^\u4e00-\u9fa5]/g, '');
  for (let i = 0; i + 1 < zh.length; i++) tokens.push(zh.slice(i, i + 2));
  return tokens;
}

// ---------- BM25 ----------
function buildBM25(docs) {
  const tokenized = docs.map((d) => tokenize(d.text));
  const tf = tokenized.map((toks) => { const m = new Map(); for (const t of toks) m.set(t, (m.get(t) || 0) + 1); return m; });
  const df = new Map();
  for (const m of tf) for (const term of m.keys()) df.set(term, (df.get(term) || 0) + 1);
  const N = docs.length;
  const avgdl = tokenized.reduce((s, t) => s + t.length, 0) / N;
  const score = (query, docIdx) => {
    const q = tokenize(query);
    const d = tokenized[docIdx];
    const dl = d.length;
    let s = 0;
    for (const term of q) {
      const f = tf[docIdx].get(term) || 0;
      if (!f) continue;
      const n = df.get(term) || 0;
      const idf = Math.log(1 + (N - n + 0.5) / (n + 0.5));
      s += idf * (f * 2.2) / (f + 1.2 * (1 - 0.75 + 0.75 * dl / avgdl));
    }
    return s;
  };
  return { N, avgdl, score };
}

function bm25Search(docs, index, query, k) {
  const ranked = docs.map((_, i) => ({ idx: i, score: index.score(query, i) }))
    .filter((r) => r.score > 0)
    .sort((a, b) => b.score - a.score)
    .slice(0, k);
  return ranked;
}

// ---------- 向量检索 ----------
async function denseSearch(client, query, k) {
  const vec = await embedOne(query);
  const res = await client.query(COLLECTION, { query: vec, limit: k, with_payload: true });
  return res.points.map((p) => ({ docId: p.payload?.docId, score: p.score }));
}

// ---------- RRF 融合 ----------
function rrfFuse(rankLists, k = 60) {
  const scores = new Map();
  for (const list of rankLists) {
    list.forEach((item, rank) => {
      scores.set(item.key, (scores.get(item.key) || 0) + 1 / (k + rank + 1));
    });
  }
  return [...scores.entries()].sort((a, b) => b[1] - a[1]);
}

// ---------- 图谱召回（查询时图扩展：命中职业→补其技能/晋升转岗职业，命中技能→补其职业） ----------
function buildGraphRank(dense, bm, docs, graph, careerPaths) {
  const { careerSkillIds, skillCareerIds } = graph;
  const docById = new Map(docs.map((d) => [d.id, d]));
  const careerDocIdByName = new Map(docs.filter((d) => d.type === 'career').map((d) => [d.name, d.id]));

  // 汇总两路的 top 候选（docId -> 排名，越小越靠前）
  const candidates = new Map();
  const put = (docId, rank) => { if (!candidates.has(docId) || rank < candidates.get(docId)) candidates.set(docId, rank); };
  dense.forEach((r, i) => put(r.docId, i));
  bm.forEach((r, i) => put(docs[r.idx].id, i));

  // 按排名取 top 候选做一跳扩展
  const topCandidates = [...candidates.entries()].sort((a, b) => a[1] - b[1]).slice(0, 5);

  const expanded = [];
  const seen = new Set();
  for (const [docId, parentRank] of topCandidates) {
    const doc = docById.get(docId);
    if (!doc) continue;
    const numericId = Number(doc.id.split(':')[1]);
    if (doc.type === 'career') {
      // 职业 → 其技能
      const skillIds = careerSkillIds.get(numericId) || [];
      for (const sid of skillIds.slice(0, 6)) {
        const key = `skill:${sid}`;
        if (!seen.has(key)) { seen.add(key); expanded.push({ key, parentRank }); }
      }
      // 职业 → 晋升/转岗职业
      const related = careerPaths.get(doc.name);
      if (related) {
        for (const rname of related) {
          const rdocId = careerDocIdByName.get(rname);
          if (rdocId && !seen.has(rdocId)) { seen.add(rdocId); expanded.push({ key: rdocId, parentRank }); }
        }
      }
    } else if (doc.type === 'skill') {
      // 技能 → 其职业
      const careerIds = skillCareerIds.get(numericId) || [];
      for (const cid of careerIds.slice(0, 6)) {
        const key = `career:${cid}`;
        if (!seen.has(key)) { seen.add(key); expanded.push({ key, parentRank }); }
      }
    }
  }
  expanded.sort((a, b) => a.parentRank - b.parentRank);
  return expanded.map((e) => ({ key: e.key }));
}

// ---------- 混合检索（可选图谱召回） ----------
async function hybridSearch(query, topK, opts = {}) {
  const { useGraph = false } = opts;
  const docs = await loadDocs();
  const graph = await loadGraph();
  const careerPaths = await loadCareerPaths();
  const index = buildBM25(docs);
  const client = new QdrantClient({ url: QDRANT_URL });

  const docIdxById = new Map(docs.map((d, i) => [d.id, i]));

  const dense = await denseSearch(client, query, topK * 2);
  const denseRank = dense.map((r) => ({ key: r.docId }));

  const bm = bm25Search(docs, index, query, topK * 2);
  const bmRank = bm.map((r) => ({ key: docs[r.idx].id }));

  const rankLists = [denseRank, bmRank];
  if (useGraph) rankLists.push(buildGraphRank(dense, bm, docs, graph, careerPaths));

  const fused = rrfFuse(rankLists);
  return fused.slice(0, topK).map(([docId, score]) => {
    const idx = docIdxById.get(docId);
    const d = idx != null ? docs[idx] : { id: docId, type: '?', name: docId };
    return { ...d, score: +score.toFixed(5) };
  });
}

module.exports = { loadDocs, buildBM25, bm25Search, denseSearch, hybridSearch, tokenize };
