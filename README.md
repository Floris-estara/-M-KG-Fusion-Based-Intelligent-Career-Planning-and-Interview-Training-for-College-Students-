# AI 大学生职业规划智能体

> 基于 LLM 与知识图谱（KG）融合的智能职业规划与面试训练系统，国家级大学生创新创业训练计划项目（编号 202610541008）。

## ✨ 项目亮点

- 🎯 **量化可证**：混合检索 Recall@10 = 71.5%、MRR 0.839；RAG 使回答数据忠实度从 38% → 88%
- 🤖 **完整 Agent**：LangChain4j 实现 6 工具 tool-calling Agent，多步自主推理 + 多轮记忆，单次规划完成 16 步工具调用
- 🧠 **三库协同**：MySQL（业务）+ Neo4j（知识图谱）+ Qdrant（向量检索）
- 📊 **真实数据**：从 1.6 万条招聘数据抽取 61 职业 / 129 技能，构建含 9179 岗位节点的知识图谱
- 🧪 **有测试与评估**：JUnit 单元测试 + 召回/降幻觉量化评测体系

## 🏗 技术架构

| 层 | 技术栈 |
|----|--------|
| 前端 | Vue3 + Vite + Element Plus + ECharts |
| 后端 | Spring Boot 3 + MyBatis + LangChain4j |
| 大模型 | DeepSeek（OpenAI 兼容 + function calling） |
| 关系库 | MySQL 8.0（业务数据） |
| 图数据库 | Neo4j 5.x（岗位/技能/晋升/转岗知识图谱） |
| 向量库 | Qdrant（语义检索） |
| Embedding | bge-base-zh-v1.5（本地 ONNX 推理） |

## 🚀 核心功能

- **职业规划 Agent**：基于 LangChain4j 的 tool-calling Agent，6 个工具（MySQL 职业库 / Qdrant 语义检索 / Neo4j 图谱路径），自主调用、基于真实数据回答，返回可观测推理链
- **混合检索**：向量 + BM25 + 知识图谱召回三路融合（RRF），自然语言搜职业/技能
- **职业匹配**：AHP 层次分析法 + 知识图谱晋升/转岗路径 + 强化学习（多臂老虎机）优化学习路径
- **AI 能力测评**：COMET 职业能力测评、8 维能力雷达图
- **模拟面试**：303 题技术题库 + AI 打分 + 面试报告
- **学习规划**：自适应学习路径、技能差距分析

## 📊 量化指标

### 混合检索（A/B/C 对比，k=10）

| 方法 | Recall@10 | Hit@10 | MRR |
|------|-----------|--------|-----|
| 纯向量检索 | 59.0% | 100% | 0.650 |
| 混合检索（向量+BM25） | 64.5% | 100% | 0.739 |
| 混合+图谱召回 | **71.5%** | 100% | **0.839** |

### 降幻觉（数据忠实度）

纯 LLM 38% → 带工具 Agent **88%**

## 🚀 快速开始

### 一键启动（Windows）

```powershell
powershell -ExecutionPolicy Bypass -File start.ps1
```

启动后访问：
- 前端首页：http://localhost:5173
- 智能职业搜索：http://localhost:5173/#/hybrid-search

### 手动启动

```bash
# 1. 基础设施：MySQL + Neo4j(bolt://localhost:7687) + Qdrant
docker run -d -p 6333:6333 qdrant/qdrant

# 2. Node AI 服务（端口 3000）
node server.js

# 3. Spring Boot 后端（端口 8080）
cd coursedesign && mvnw spring-boot:run -Dspring-boot.run.profiles=local

# 4. 前端（端口 5173）
cd coursedesignfront && npm install && npm run dev
```

## 🔬 数据与评测复现

```bash
# 数据抽取（Boss 直聘 JD → MySQL）
node scripts/extract_career_skills.js && node scripts/import_extracted.js

# 向量检索 + 召回评估
node vector/ingest.js --reset && node vector/eval_hybrid.js 10

# 降幻觉评估
node evaluation/hallucination_eval.js

# 面试题库抽取
node scripts/extract_interview_bank.js

# 单元测试
cd coursedesign && mvnw test
```

## 👤 测试账号

| 用户名 | 密码 | 角色 |
|--------|------|------|
| admin | admin123 | 管理员 |
| test | 123456 | 普通用户 |

## 📁 目录结构

```
├── coursedesign/          # Spring Boot 后端（含 Agent、单元测试）
├── coursedesignfront/     # Vue3 前端
├── server.js              # Node AI 服务（画像/图谱/DeepSeek）
├── vector/                # 向量检索（embedding / 混合检索 / 评估）
├── evaluation/            # 召回评估 + 降幻觉评估
├── scripts/               # 数据抽取 / 导入脚本
└── schema_seed_local.sql  # 建库脚本
```

## 📄 说明

- 密钥不随仓库提交，本地配置见 `application-local.properties`（后端）与 `.env`（Node）
- 数据来源于公开的 Boss 直聘招聘 JD（约 1.6 万条），仅用于教学/课程设计
