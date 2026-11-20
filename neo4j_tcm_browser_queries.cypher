:style
node.Career {
  caption: '{name}';
  size: 50px;
  color: #d97706;
  border-color: #92400e;
  text-color-internal: #ffffff;
}

node.Skill {
  caption: '{name}';
  size: 42px;
  color: #0ea5e9;
  border-color: #0369a1;
  text-color-internal: #ffffff;
}

node.Resource {
  caption: '{name}';
  size: 38px;
  color: #10b981;
  border-color: #047857;
  text-color-internal: #ffffff;
}

node.LearningPath {
  caption: '{name}';
  size: 40px;
  color: #8b5cf6;
  border-color: #6d28d9;
  text-color-internal: #ffffff;
}

node.PathNode {
  caption: '{displayName}';
  size: 44px;
  color: #ec4899;
  border-color: #be185d;
  text-color-internal: #ffffff;
}

node.User {
  caption: '{name}';
  size: 34px;
  color: #64748b;
  border-color: #334155;
  text-color-internal: #ffffff;
}

MATCH p=(c:Career)-[:USES_METHOD|HANDLES|FOCUSES_ON|REQUIRES|HAS_PATH]->(n)
WHERE c.name IN ['中医师','中药师','针灸推拿师','中医健康管理师','中医康复治疗师','中医理疗师','中医馆健康咨询师']
RETURN p
LIMIT 300;

MATCH p=(c:Career)-[:HAS_PATH]->(lp:LearningPath)-[:HAS_NODE]->(pn:PathNode)-[:TARGETS_SKILL]->(s:Skill)
WHERE c.name IN ['中医师','中药师','针灸推拿师','中医健康管理师','中医康复治疗师','中医理疗师','中医馆健康咨询师']
RETURN p
LIMIT 300;

MATCH p=(c:Career)-[:REQUIRES]->(s:Skill)-[:HAS_RESOURCE]->(r:Resource)
WHERE c.name IN ['中医师','中药师','针灸推拿师','中医健康管理师','中医康复治疗师','中医理疗师','中医馆健康咨询师']
RETURN p
LIMIT 300;

MATCH p=(c:Career)-[*1..3]-(n)
WHERE c.name IN ['中医师','中药师','针灸推拿师','中医健康管理师','中医康复治疗师','中医理疗师','中医馆健康咨询师']
RETURN p
LIMIT 300;
