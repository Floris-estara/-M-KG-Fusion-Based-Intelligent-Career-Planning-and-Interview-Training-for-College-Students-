// 职业→职业路径（晋升 NEXT_ROLE / 转岗 CAN_SWITCH_TO），基于新职业集
// 晋升路径
MATCH (a:Career {name:'测试工程师'}), (b:Career {name:'测试开发工程师'}) MERGE (a)-[:NEXT_ROLE]->(b);
MATCH (a:Career {name:'数据分析师'}), (b:Career {name:'数据挖掘工程师'}) MERGE (a)-[:NEXT_ROLE]->(b);
MATCH (a:Career {name:'数据挖掘工程师'}), (b:Career {name:'算法工程师'}) MERGE (a)-[:NEXT_ROLE]->(b);
MATCH (a:Career {name:'数据开发工程师'}), (b:Career {name:'大数据开发工程师'}) MERGE (a)-[:NEXT_ROLE]->(b);
MATCH (a:Career {name:'大数据开发工程师'}), (b:Career {name:'数据架构师'}) MERGE (a)-[:NEXT_ROLE]->(b);
MATCH (a:Career {name:'前端开发工程师'}), (b:Career {name:'全栈开发工程师'}) MERGE (a)-[:NEXT_ROLE]->(b);
MATCH (a:Career {name:'后端开发工程师'}), (b:Career {name:'架构师'}) MERGE (a)-[:NEXT_ROLE]->(b);
MATCH (a:Career {name:'全栈开发工程师'}), (b:Career {name:'架构师'}) MERGE (a)-[:NEXT_ROLE]->(b);
MATCH (a:Career {name:'算法工程师'}), (b:Career {name:'架构师'}) MERGE (a)-[:NEXT_ROLE]->(b);
MATCH (a:Career {name:'运维工程师'}), (b:Career {name:'运维开发工程师'}) MERGE (a)-[:NEXT_ROLE]->(b);
MATCH (a:Career {name:'网络工程师'}), (b:Career {name:'网络安全工程师'}) MERGE (a)-[:NEXT_ROLE]->(b);
// 转岗路径
MATCH (a:Career {name:'后端开发工程师'}), (b:Career {name:'全栈开发工程师'}) MERGE (a)-[:CAN_SWITCH_TO]->(b);
MATCH (a:Career {name:'前端开发工程师'}), (b:Career {name:'全栈开发工程师'}) MERGE (a)-[:CAN_SWITCH_TO]->(b);
MATCH (a:Career {name:'后端开发工程师'}), (b:Career {name:'大数据开发工程师'}) MERGE (a)-[:CAN_SWITCH_TO]->(b);
MATCH (a:Career {name:'数据分析师'}), (b:Career {name:'数据挖掘工程师'}) MERGE (a)-[:CAN_SWITCH_TO]->(b);
MATCH (a:Career {name:'测试工程师'}), (b:Career {name:'测试开发工程师'}) MERGE (a)-[:CAN_SWITCH_TO]->(b);
MATCH (a:Career {name:'算法工程师'}), (b:Career {name:'数据分析师'}) MERGE (a)-[:CAN_SWITCH_TO]->(b);
MATCH (a:Career {name:'Java开发工程师'}), (b:Career {name:'后端开发工程师'}) MERGE (a)-[:CAN_SWITCH_TO]->(b);
RETURN 'career paths seeded' AS status;
