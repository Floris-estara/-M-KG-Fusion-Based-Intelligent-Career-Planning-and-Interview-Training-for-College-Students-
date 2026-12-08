/**
 * 本地 embedding 模块（Transformers.js + bge-small-zh-v1.5，512 维）
 * 走 hf-mirror.com 国内镜像，避免 huggingface.co 被墙。
 */
const { pipeline, env } = require('@xenova/transformers');

env.remoteHost = 'https://hf-mirror.com';
env.allowRemoteModels = true;

const MODEL = 'Xenova/bge-base-zh-v1.5';

let embedder = null;

async function getEmbedder() {
  if (!embedder) {
    console.log(`[embedder] 加载模型 ${MODEL} ...`);
    embedder = await pipeline('feature-extraction', MODEL);
    console.log('[embedder] 模型就绪');
  }
  return embedder;
}

/**
 * 批量向量化，texts 为字符串数组，返回二维数组 [[...dims], ...]
 */
async function embedBatch(texts) {
  const p = await getEmbedder();
  const out = await p(texts, { pooling: 'mean', normalize: true });
  return out.tolist();
}

/** 单条向量化，返回一维数组 */
async function embedOne(text) {
  const list = await embedBatch([text]);
  return list[0];
}

module.exports = { embedBatch, embedOne, getEmbedder, MODEL };
