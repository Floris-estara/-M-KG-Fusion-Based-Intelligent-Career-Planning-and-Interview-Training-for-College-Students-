// Seed NEXT_ROLE / CAN_SWITCH_TO edges for acceptance.
// Covers the 5 careers used by /api/quality/graph-audit.
//
// How to import (Neo4j Browser):
//   :source neo4j_seed_career_paths.cypher
//
// Or via cypher-shell:
//   cypher-shell -a bolt://localhost:7687 -u neo4j -p <password> -f neo4j_seed_career_paths.cypher

// -------- Career nodes (ensure exist) --------
UNWIND [
  '算法工程师',
  '算法工程师（偏应用与落地）',
  '算法工程师（应用方向）',
  '算法工程师/研究员',
  '算法工程师（初级/助理）',
  '资深算法工程师',
  '算法负责人/算法总监',
  '数据科学家',
  '推荐系统工程师',
  'NLP/LLM应用工程师',
  '数据工程师'
] AS cname
MERGE (:Career {name: cname});

// -------- Vertical promotion paths (NEXT_ROLE) --------
MATCH (c0:Career {name:'算法工程师（初级/助理）'})
MATCH (c1:Career {name:'算法工程师'})
MERGE (c0)-[r:NEXT_ROLE]->(c1)
SET r.weight = coalesce(r.weight, 76),
    r.reason = coalesce(r.reason, 'junior_to_standard');

MATCH (c0:Career {name:'算法工程师'})
MATCH (c1:Career {name:'资深算法工程师'})
MERGE (c0)-[r:NEXT_ROLE]->(c1)
SET r.weight = coalesce(r.weight, 82),
    r.reason = coalesce(r.reason, 'experience_and_impact');

MATCH (c0:Career {name:'资深算法工程师'})
MATCH (c1:Career {name:'算法负责人/算法总监'})
MERGE (c0)-[r:NEXT_ROLE]->(c1)
SET r.weight = coalesce(r.weight, 78),
    r.reason = coalesce(r.reason, 'leadership_and_system_design');

MATCH (c0:Career {name:'算法工程师（应用方向）'})
MATCH (c1:Career {name:'资深算法工程师'})
MERGE (c0)-[r:NEXT_ROLE]->(c1)
SET r.weight = coalesce(r.weight, 74),
    r.reason = coalesce(r.reason, 'application_to_senior');

MATCH (c0:Career {name:'算法工程师（偏应用与落地）'})
MATCH (c1:Career {name:'资深算法工程师'})
MERGE (c0)-[r:NEXT_ROLE]->(c1)
SET r.weight = coalesce(r.weight, 73),
    r.reason = coalesce(r.reason, 'delivery_to_senior');

MATCH (c0:Career {name:'算法工程师/研究员'})
MATCH (c1:Career {name:'资深算法工程师'})
MERGE (c0)-[r:NEXT_ROLE]->(c1)
SET r.weight = coalesce(r.weight, 75),
    r.reason = coalesce(r.reason, 'research_to_senior');

// -------- Switch paths (CAN_SWITCH_TO) --------
// Requirement: at least 5 careers, each has >= 2 switch paths.

// 1) 算法工程师
MATCH (c:Career {name:'算法工程师'})
MATCH (a:Career {name:'数据科学家'})
MATCH (b:Career {name:'推荐系统工程师'})
MERGE (c)-[r1:CAN_SWITCH_TO]->(a)
SET r1.weight = coalesce(r1.weight, 79),
    r1.reason = coalesce(r1.reason, 'math_stats_feature_engineering_overlap');
MERGE (c)-[r2:CAN_SWITCH_TO]->(b)
SET r2.weight = coalesce(r2.weight, 81),
    r2.reason = coalesce(r2.reason, 'ranking_recall_modeling_overlap');

// 2) 算法工程师（应用方向）
MATCH (c:Career {name:'算法工程师（应用方向）'})
MATCH (a:Career {name:'NLP/LLM应用工程师'})
MATCH (b:Career {name:'推荐系统工程师'})
MERGE (c)-[r1:CAN_SWITCH_TO]->(a)
SET r1.weight = coalesce(r1.weight, 78),
    r1.reason = coalesce(r1.reason, 'llm_application_pipeline_and_prompting');
MERGE (c)-[r2:CAN_SWITCH_TO]->(b)
SET r2.weight = coalesce(r2.weight, 76),
    r2.reason = coalesce(r2.reason, 'online_inference_and_feature_platform');

// 3) 算法工程师（偏应用与落地）
MATCH (c:Career {name:'算法工程师（偏应用与落地）'})
MATCH (a:Career {name:'数据工程师'})
MATCH (b:Career {name:'NLP/LLM应用工程师'})
MERGE (c)-[r1:CAN_SWITCH_TO]->(a)
SET r1.weight = coalesce(r1.weight, 74),
    r1.reason = coalesce(r1.reason, 'data_pipeline_serving_platform_overlap');
MERGE (c)-[r2:CAN_SWITCH_TO]->(b)
SET r2.weight = coalesce(r2.weight, 75),
    r2.reason = coalesce(r2.reason, 'model_serving_and_integration_overlap');

// 4) 算法工程师/研究员
MATCH (c:Career {name:'算法工程师/研究员'})
MATCH (a:Career {name:'数据科学家'})
MATCH (b:Career {name:'NLP/LLM应用工程师'})
MERGE (c)-[r1:CAN_SWITCH_TO]->(a)
SET r1.weight = coalesce(r1.weight, 72),
    r1.reason = coalesce(r1.reason, 'experimentation_and_modeling_overlap');
MERGE (c)-[r2:CAN_SWITCH_TO]->(b)
SET r2.weight = coalesce(r2.weight, 73),
    r2.reason = coalesce(r2.reason, 'research_to_applied_llm_transfer');

// 5) 算法工程师（初级/助理）
MATCH (c:Career {name:'算法工程师（初级/助理）'})
MATCH (a:Career {name:'数据工程师'})
MATCH (b:Career {name:'数据科学家'})
MERGE (c)-[r1:CAN_SWITCH_TO]->(a)
SET r1.weight = coalesce(r1.weight, 71),
    r1.reason = coalesce(r1.reason, 'etl_sql_python_foundation');
MERGE (c)-[r2:CAN_SWITCH_TO]->(b)
SET r2.weight = coalesce(r2.weight, 69),
    r2.reason = coalesce(r2.reason, 'stats_and_analysis_foundation');

