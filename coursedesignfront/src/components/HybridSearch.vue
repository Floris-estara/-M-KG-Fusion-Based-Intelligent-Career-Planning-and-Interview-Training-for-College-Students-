<template>
	<div class="hybrid-search">
		<h2>智能职业搜索</h2>
		<p class="subtitle">向量检索 + BM25 关键词 + 知识图谱召回 三路融合，用自然语言搜职业/技能</p>

		<div class="search-bar">
			<el-input v-model="query" placeholder="例如：我想做前端开发 / 数据分析需要什么技能 / Java后端" size="large" clearable @keyup.enter="search" />
			<el-button type="primary" size="large" :loading="loading" @click="search">搜索</el-button>
		</div>

		<el-radio-group v-model="k" size="small" style="margin: 12px 0;">
			<el-radio-button :value="5">Top5</el-radio-button>
			<el-radio-button :value="10">Top10</el-radio-button>
		</el-radio-group>

		<div v-if="results.length" class="results">
			<el-card v-for="(r, i) in results" :key="i" class="result-item" shadow="hover">
				<div class="result-header">
					<el-tag :type="tagType(r.type)" size="small">{{ typeLabel(r.type) }}</el-tag>
					<span class="result-name">{{ r.name }}</span>
					<span class="result-score">score {{ r.score }}</span>
				</div>
				<div class="result-text">{{ r.text }}</div>
			</el-card>
		</div>
		<el-empty v-else-if="searched && !loading" description="暂无结果，换个说法试试" />
	</div>
</template>

<script setup>
import { ref } from 'vue'
import axios from 'axios'

const NODE_BASE = String(import.meta.env.VITE_NODE_AI_BASE || 'http://127.0.0.1:3000').replace(/\/$/, '')

const query = ref('')
const k = ref(10)
const loading = ref(false)
const searched = ref(false)
const results = ref([])

function typeLabel(t) {
	return { career: '职业', skill: '技能', resource: '资源' }[t] || t
}
function tagType(t) {
	return { career: 'primary', skill: 'success', resource: 'warning' }[t] || 'info'
}

async function search() {
	const q = query.value.trim()
	if (!q) return
	loading.value = true
	searched.value = true
	try {
		const { data } = await axios.get(`${NODE_BASE}/api/search/hybrid`, { params: { q, k: k.value } })
		results.value = (data && data.data) || []
	} catch (e) {
		results.value = []
		console.error('混合检索失败', e)
	} finally {
		loading.value = false
	}
}
</script>

<style scoped>
.hybrid-search { max-width: 860px; margin: 0 auto; padding: 20px; }
.subtitle { color: #909399; font-size: 13px; margin-bottom: 16px; }
.search-bar { display: flex; gap: 12px; }
.search-bar .el-input { flex: 1; }
.result-item { margin-bottom: 10px; }
.result-header { display: flex; align-items: center; gap: 10px; margin-bottom: 8px; }
.result-name { font-weight: 600; font-size: 15px; }
.result-score { margin-left: auto; color: #909399; font-size: 12px; }
.result-text { color: #606266; font-size: 13px; line-height: 1.6; }
</style>
