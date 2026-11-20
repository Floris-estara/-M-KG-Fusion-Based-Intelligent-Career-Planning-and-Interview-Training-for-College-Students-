// =============================================================================
// Neo4j Browser — 录屏专用：高对比样式 + 清晰子图查询
// 用法：先整段运行「:style」块，再运行下面「镜头」里的 MATCH（已写成字面量，无需参数）。
// 录屏建议：Browser 右下角缩放到 125%～150%。
//
// —— 以下名字来自本机库实测（scripts/neo4j_probe_names.js 连接 bolt://localhost:7687）：
// Career 含「算法」：算法工程师、中级算法工程师、资深算法工程师、算法工程师（应用方向）…
// City：长沙、上海、北京、深圳、杭州、广州、成都 等均存在。
// User.id 示例：158、159、77…（字符串）。
// 注意：本库中 Job 节点「算法工程师」无 REQUIRES_SKILL→SkillTag 边（0 条）；镜头 6 用「测试工程师」
//       （约 2000+ 条技能边，下面 LIMIT 截断便于录屏）。
// =============================================================================
//
// —— 若你坚持使用 $career / $city 等占位符，必须先在本 Browser 里执行下面**一整行**（Neo4j 5 常用）：
// :params {career: "算法工程师", city: "长沙", job: "算法工程师", userId: "1"}
// 注意：`:params` 与 `{` 之间要有空格；键名与上面查询里的 $career、$city、$job、$userId 一致。
// Neo4j 4 可试：:params career => '算法工程师', city => '长沙', job => '算法工程师', userId => '1'
// 执行 :params 后左侧应出现参数提示；再运行带 $ 的语句才不会报 ParameterMissing。
// =============================================================================

:style

/* —— 节点：大、色块区分明显、白字易读 —— */
node.Career {
  caption: '{name}';
  size: 56px;
  color: #ea580c;
  border-color: #9a3412;
  text-color-internal: #ffffff;
}

node.Job {
  caption: '{name}';
  size: 48px;
  color: #2563eb;
  border-color: #1e3a8a;
  text-color-internal: #ffffff;
}

node.Skill {
  caption: '{name}';
  size: 40px;
  color: #06b6d4;
  border-color: #0e7490;
  text-color-internal: #ffffff;
}

node.SkillTag {
  caption: '{name}';
  size: 28px;
  color: #94a3b8;
  border-color: #475569;
  text-color-internal: #0f172a;
}

node.City {
  caption: '{name}';
  size: 44px;
  color: #16a34a;
  border-color: #14532d;
  text-color-internal: #ffffff;
}

node.Major {
  caption: '{name}';
  size: 42px;
  color: #ca8a04;
  border-color: #854d0e;
  text-color-internal: #ffffff;
}

node.User {
  caption: '{id}';
  size: 52px;
  color: #7c3aed;
  border-color: #4c1d95;
  text-color-internal: #ffffff;
}

node.Quality {
  caption: '{name}';
  size: 36px;
  color: #db2777;
  border-color: #9d174d;
  text-color-internal: #ffffff;
}

node.SoftSkill {
  caption: '{name}';
  size: 34px;
  color: #8b5cf6;
  border-color: #5b21b6;
  text-color-internal: #ffffff;
}

node.Internship {
  caption: '{company}';
  size: 32px;
  color: #0891b2;
  border-color: #155e75;
  text-color-internal: #ffffff;
}

node.Project {
  caption: '{name}';
  size: 32px;
  color: #0d9488;
  border-color: #115e59;
  text-color-internal: #ffffff;
}

node.Task {
  caption: '{name}';
  size: 26px;
  color: #64748b;
  border-color: #334155;
  text-color-internal: #f8fafc;
}

node.CometDimension {
  caption: '{name}';
  size: 38px;
  color: #dc2626;
  border-color: #991b1b;
  text-color-internal: #ffffff;
}

/* —— 关系：加粗、颜色区分 —— */
relationship.ALIGNS_WITH { color: #2563eb; shaft-width: 4px; }
relationship.REQUIRES_SKILL { color: #64748b; shaft-width: 3px; }
relationship.MAPS_TO { color: #94a3b8; shaft-width: 2px; }
relationship.REQUIRES { color: #ea580c; shaft-width: 3px; }
relationship.NEXT_ROLE { color: #16a34a; shaft-width: 4px; }
relationship.CAN_SWITCH_TO { color: #ca8a04; shaft-width: 4px; }
relationship.IN_CITY { color: #15803d; shaft-width: 3px; }
relationship.HOT_QUALITY { color: #db2777; shaft-width: 3px; }
relationship.TARGETS { color: #7c3aed; shaft-width: 4px; }
relationship.TARGET_JOB { color: #4338ca; shaft-width: 4px; }
relationship.HAS_SKILL { color: #059669; shaft-width: 3px; }
relationship.LACKS_SKILL { color: #dc2626; shaft-width: 3px; }


// -----------------------------------------------------------------------------
// 镜头 1 — 以「职业」为中心：对齐岗位 + 岗位技能（直接可跑；改引号内职业名即可）
// -----------------------------------------------------------------------------
MATCH p=(c:Career {name: '算法工程师'})-[:ALIGNS_WITH]->(j:Job)-[rs:REQUIRES_SKILL]->(t:SkillTag)-[:MAPS_TO]->(s:Skill)
RETURN p
LIMIT 120;

// 带参数版（仅当你已执行 :params {career: "..."} 时使用）：
// MATCH p=(c:Career {name: $career})-[:ALIGNS_WITH]->(j:Job)-[rs:REQUIRES_SKILL]->(t:SkillTag)-[:MAPS_TO]->(s:Skill)
// RETURN p LIMIT 120;


// -----------------------------------------------------------------------------
// 镜头 2 — 同一职业：Career 直接 REQUIRES 的技能
// -----------------------------------------------------------------------------
MATCH p=(c:Career {name: '算法工程师'})-[r:REQUIRES]->(s:Skill)
RETURN p
LIMIT 80;


// -----------------------------------------------------------------------------
// 镜头 3 — 城市热度：城 → 岗 → 技能（改引号内城市名）
// -----------------------------------------------------------------------------
MATCH p=(city:City {name: '长沙'})<-[:IN_CITY]-(j:Job)-[rs:REQUIRES_SKILL]->(t:SkillTag)-[:MAPS_TO]->(s:Skill)
RETURN p
LIMIT 100;


// -----------------------------------------------------------------------------
// 镜头 4 — 发展路径：晋升链 + 转行链
// -----------------------------------------------------------------------------
MATCH p=(c:Career {name: '算法工程师'})-[:NEXT_ROLE*1..2]->(n:Career)
RETURN p
LIMIT 25;

MATCH p=(c:Career {name: '算法工程师'})-[:CAN_SWITCH_TO*1..2]->(n:Career)
RETURN p
LIMIT 25;


// -----------------------------------------------------------------------------
// 镜头 5 — 用户画像子图（User.id 为字符串；改成你的 userId）
// -----------------------------------------------------------------------------
MATCH p=(u:User {id: '158'})-[:TARGETS|TARGET_JOB|LOCATED_IN|MAJORED_IN|HAS_SKILL|LACKS_SKILL]->(n)
RETURN p
LIMIT 80;


// -----------------------------------------------------------------------------
// 镜头 6 — 单岗位「技能星云」（本库：测试工程师 技能边极多，截断后适合录屏）
// 若你要换岗：MATCH (j:Job)-[:REQUIRES_SKILL]->() WITH j, count(*) AS c WHERE c>50 RETURN j.name, c ORDER BY c DESC LIMIT 15;
// -----------------------------------------------------------------------------
MATCH (j:Job {name: '测试工程师'})
MATCH p=(j)-[rs:REQUIRES_SKILL]->(t:SkillTag)-[:MAPS_TO]->(s:Skill)
RETURN p
LIMIT 45;


// -----------------------------------------------------------------------------
// 镜头 6b — 仍想展示「算法工程师」职业链：用 Career→对齐的 Job→技能（避免单独 Job「算法工程师」无技能边）
// -----------------------------------------------------------------------------
MATCH p=(c:Career {name: '算法工程师'})-[:ALIGNS_WITH]->(j:Job)-[rs:REQUIRES_SKILL]->(t:SkillTag)-[:MAPS_TO]->(s:Skill)
RETURN p
LIMIT 50;
