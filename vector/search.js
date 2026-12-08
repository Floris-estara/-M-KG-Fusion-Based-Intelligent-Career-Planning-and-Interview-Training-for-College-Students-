/**
 * 语义检索演示：输入自然语言查询 → 向量 → Qdrant top-k
 * 用法：node vector/search.js "我想做前端开发" 10
 */
const { QdrantClient } = require('@qdrant/js-client-rest');
const { embedOne } = require('./embedder');

const QDRANT_URL = process.env.QDRANT_URL || 'http://localhost:6333';
const COLLECTION = 'career_kb';

(async () => {
  const query = process.argv[2] || '我想做前端开发';
  const k = Number(process.argv[3] || 10);

  const client = new QdrantClient({ url: QDRANT_URL });
  const vec = await embedOne(query);

  const res = await client.query(COLLECTION, {
    query: vec,
    limit: k,
    with_payload: true,
  });

  console.log(`\n查询: "${query}"  top-${k}:`);
  res.points.forEach((r, i) => {
    const p = r.payload || {};
    console.log(
      `  ${i + 1}. [${p.type}] ${p.name}   (score=${r.score.toFixed(4)})`
    );
  });
})().catch((e) => {
  console.error('[search] 失败:', e.message);
  process.exit(1);
});
