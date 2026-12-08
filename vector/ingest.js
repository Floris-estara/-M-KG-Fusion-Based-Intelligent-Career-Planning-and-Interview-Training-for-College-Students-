/**
 * 向量导入：MySQL 业务数据（职业/技能/资源）→ embedding → Qdrant
 * 用法：node vector/ingest.js [--reset]
 */
require('dotenv').config({ path: require('path').join(__dirname, '..', '.env') });
const { QdrantClient } = require('@qdrant/js-client-rest');
const { embedBatch, MODEL } = require('./embedder');
const { loadDocs } = require('./docs');

const QDRANT_URL = process.env.QDRANT_URL || 'http://localhost:6333';
const COLLECTION = 'career_kb';
const BATCH = 32;

(async () => {
  const RESET = process.argv.includes('--reset');
  const client = new QdrantClient({ url: QDRANT_URL });

  const docs = await loadDocs();
  console.log(`[ingest] 共 ${docs.length} 条文档（职业/技能/资源）`);

  const collections = await client.getCollections();
  const exists = collections.collections.some((c) => c.name === COLLECTION);

  if (exists && RESET) {
    await client.deleteCollection(COLLECTION);
    console.log('[ingest] 已删除旧 collection');
  }

  if (!exists || RESET) {
    const sampleVec = (await embedBatch(['维度探测']))[0];
    await client.createCollection(COLLECTION, {
      vectors: { size: sampleVec.length, distance: 'Cosine' },
    });
    console.log('[ingest] 已创建 collection:', COLLECTION, '维度:', sampleVec.length);
  }

  // 批量向量化 + upsert
  let nextId = 1;
  for (let i = 0; i < docs.length; i += BATCH) {
    const chunk = docs.slice(i, i + BATCH);
    const vecs = await embedBatch(chunk.map((d) => d.text));
    const points = chunk.map((d, j) => ({
      id: nextId++,
      vector: vecs[j],
      payload: { docId: d.id, text: d.text, type: d.type, name: d.name },
    }));
    await client.upsert(COLLECTION, { wait: true, points });
    console.log(`[ingest] 已导入 ${Math.min(i + BATCH, docs.length)}/${docs.length}`);
  }

  const info = await client.getCollection(COLLECTION);
  console.log(`[ingest] 完成。collection="${COLLECTION}" points=${info.points_count} 模型=${MODEL}`);
})().catch((e) => {
  console.error('[ingest] 失败:', e.message);
  process.exit(1);
});
