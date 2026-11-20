/**
 * Neo4j 职业层（Career / Skill / Resource / LearningPath）来自 MySQL 迁移。
 * JD 岗位子图请使用 build_jd22_kg_neo4j.js，再用 bridge_career_jd_kg.js 做 SkillTag→Skill、Career→Job 对齐。
 */
require('dotenv').config();
const mysql = require('mysql2/promise');
const neo4j = require('neo4j-driver');

const MYSQL_CONFIG = {
  host: process.env.MYSQL_HOST || 'YOUR-DB-HOST',
  port: Number(process.env.MYSQL_PORT || 43306),
  user: process.env.MYSQL_USER || '202312010708',
  password: process.env.MYSQL_PASSWORD || '',
  database: process.env.MYSQL_DATABASE || 'coursedesign202312010708',
  charset: 'utf8mb4',
};

const NEO4J_URI = process.env.NEO4J_URI || 'bolt://localhost:7687';
const NEO4J_USER = process.env.NEO4J_USER || 'neo4j';
const NEO4J_PASSWORD = process.env.NEO4J_PASSWORD || 'neo4j123456';
const shouldReset = process.argv.includes('--reset');

const TCM_CAREER_RELATIONS = {
  '中医师': {
    USES_METHOD: ['辨证论治', '中医基础理论'],
    FOCUSES_ON: ['方剂学基础', '沟通能力'],
  },
  '中药师': {
    HANDLES: ['中药鉴定与调剂', '方剂学基础'],
    FOCUSES_ON: ['中医基础理论'],
  },
  '针灸推拿师': {
    USES_METHOD: ['经络腧穴基础', '针灸推拿基础'],
    FOCUSES_ON: ['康复评估', '沟通能力'],
  },
  '中医健康管理师': {
    USES_METHOD: ['体质辨识', '中医养生指导'],
    FOCUSES_ON: ['中医健康宣教', '客户随访管理'],
  },
  '中医康复治疗师': {
    USES_METHOD: ['针灸推拿基础', '康复评估'],
    FOCUSES_ON: ['体质辨识', '问题解决'],
  },
  '中医理疗师': {
    USES_METHOD: ['艾灸拔罐基础', '针灸推拿基础'],
    FOCUSES_ON: ['经络腧穴基础', '沟通能力'],
  },
  '中医馆健康咨询师': {
    USES_METHOD: ['体质辨识', '中医养生指导'],
    FOCUSES_ON: ['中医健康宣教', '客户随访管理', '沟通能力'],
  },
};

async function createConstraints(session) {
  const constraints = [
    'CREATE CONSTRAINT career_id_unique IF NOT EXISTS FOR (c:Career) REQUIRE c.id IS UNIQUE',
    'CREATE CONSTRAINT skill_id_unique IF NOT EXISTS FOR (s:Skill) REQUIRE s.id IS UNIQUE',
    'CREATE CONSTRAINT resource_id_unique IF NOT EXISTS FOR (r:Resource) REQUIRE r.id IS UNIQUE',
    'CREATE CONSTRAINT user_id_unique IF NOT EXISTS FOR (u:User) REQUIRE u.id IS UNIQUE',
    'CREATE CONSTRAINT learning_path_id_unique IF NOT EXISTS FOR (p:LearningPath) REQUIRE p.id IS UNIQUE',
    'CREATE CONSTRAINT path_node_id_unique IF NOT EXISTS FOR (n:PathNode) REQUIRE n.id IS UNIQUE',
    'CREATE INDEX career_name_idx IF NOT EXISTS FOR (c:Career) ON (c.name)',
    'CREATE INDEX skill_name_idx IF NOT EXISTS FOR (s:Skill) ON (s.name)',
  ];

  for (const c of constraints) {
    try {
      await session.run(c);
    } catch (e) {
      console.warn('[MySQL迁移图] 约束/索引跳过:', (e.message || '').slice(0, 100));
    }
  }
}

async function clearGraph(session) {
  await session.run(`
    MATCH (n)
    WHERE n:Career OR n:Skill OR n:Resource OR n:User OR n:LearningPath OR n:PathNode
    DETACH DELETE n
  `);
}

async function createCareerNode(session, row) {
  await session.run(
    `MERGE (c:Career {id: $id})
     SET c.name = $name,
         c.displayName = $name,
         c.industry = $industry,
         c.description = $description,
         c.salaryRange = $salaryRange,
         c.demandTrend = $demandTrend`,
    {
      id: Number(row.id),
      name: row.career_name,
      industry: row.industry,
      description: row.description,
      salaryRange: row.salary_range,
      demandTrend: row.demand_trend,
    }
  );
}

async function createSkillNode(session, row) {
  await session.run(
    `MERGE (s:Skill {id: $id})
     SET s.name = $name,
         s.displayName = $name,
         s.skillType = $skillType,
         s.category = $category,
         s.description = $description,
         s.proficiency = $proficiency`,
    {
      id: Number(row.id),
      name: row.skill_name,
      skillType: row.skill_type,
      category: row.category,
      description: row.description,
      proficiency: row.proficiency,
    }
  );
}

async function createResourceNode(session, row) {
  await session.run(
    `MERGE (r:Resource {id: $id})
     SET r.name = $name,
         r.displayName = $name,
         r.resourceType = $resourceType,
         r.description = $description,
         r.url = $url`,
    {
      id: Number(row.id),
      name: row.resource_name,
      resourceType: row.resource_type,
      description: row.description,
      url: row.resource_url,
    }
  );
}

async function createLearningPathNode(session, row) {
  await session.run(
    `MERGE (u:User {id: $userId})
     SET u.name = $userName,
         u.displayName = $userName
     MERGE (p:LearningPath {id: $pathId})
     SET p.name = $pathName,
         p.displayName = $pathName,
         p.pathVersion = $pathVersion,
         p.status = $status
     MERGE (u)-[:HAS_PATH]->(p)`,
    {
      userId: Number(row.user_id),
      userName: `User-${row.user_id}`,
      pathId: Number(row.id),
      pathName: `Path-${row.id}`,
      pathVersion: row.path_version,
      status: row.status,
    }
  );

  if (row.target_career_id != null) {
    await session.run(
      `MATCH (p:LearningPath {id: $pathId}), (c:Career {id: $careerId})
       MERGE (p)-[:FOR_CAREER]->(c)
       MERGE (c)-[:HAS_PATH]->(p)`,
      { pathId: Number(row.id), careerId: Number(row.target_career_id) }
    );
  }
}

async function createPathNode(session, row) {
  await session.run(
    `MERGE (n:PathNode {id: $id})
     SET n.name = coalesce(n.name, 'Node-' + toString($id)),
         n.displayName = coalesce(n.displayName, 'Node-' + toString($id)),
         n.sequenceOrder = $sequenceOrder,
         n.attentionWeight = $attentionWeight,
         n.status = $status`,
    {
      id: Number(row.id),
      sequenceOrder: row.sequence_order,
      attentionWeight: row.attention_weight,
      status: row.status,
    }
  );

  await session.run(
    `MATCH (p:LearningPath {id: $pathId}), (n:PathNode {id: $nodeId})
     MERGE (p)-[r:HAS_NODE]->(n)
     SET r.sequenceOrder = $sequenceOrder,
         r.attentionWeight = $attentionWeight,
         r.status = $status`,
    {
      pathId: Number(row.path_id),
      nodeId: Number(row.id),
      sequenceOrder: row.sequence_order,
      attentionWeight: row.attention_weight,
      status: row.status,
    }
  );

  if (row.skill_id != null) {
    await session.run(
      `MATCH (n:PathNode {id: $nodeId}), (s:Skill {id: $skillId})
       MERGE (n)-[:TARGETS_SKILL]->(s)
       SET n.name = s.name,
           n.displayName = '第' + toString($sequenceOrder) + '步：' + s.name`,
      {
        nodeId: Number(row.id),
        skillId: Number(row.skill_id),
        sequenceOrder: row.sequence_order,
      }
    );
  }
}

async function createNextNodeRelations(session) {
  const result = await session.run(
    `MATCH (p:LearningPath)-[:HAS_NODE]->(n:PathNode)
     RETURN p.id AS pathId, n.id AS nodeId, n.sequenceOrder AS sequenceOrder
     ORDER BY pathId, sequenceOrder, nodeId`
  );

  let previous = null;
  for (const record of result.records) {
    const current = {
      pathId: Number(record.get('pathId')),
      nodeId: Number(record.get('nodeId')),
      sequenceOrder: Number(record.get('sequenceOrder')),
    };

    if (previous && previous.pathId === current.pathId) {
      await session.run(
        `MATCH (a:PathNode {id: $fromId}), (b:PathNode {id: $toId})
         MERGE (a)-[:NEXT_NODE]->(b)`,
        { fromId: previous.nodeId, toId: current.nodeId }
      );
    }

    previous = current;
  }
}

async function createTcmSpecificRelations(session) {
  for (const [careerName, relationGroups] of Object.entries(TCM_CAREER_RELATIONS)) {
    for (const [relationType, skillNames] of Object.entries(relationGroups)) {
      for (const skillName of skillNames) {
        await session.run(
          `MATCH (c:Career {name: $careerName}), (s:Skill {name: $skillName})
           MERGE (c)-[:${relationType}]->(s)`,
          { careerName, skillName }
        );
      }
    }
  }
}

async function normalizeDisplayNames(session) {
  await session.run(`
    MATCH (n)
    WHERE n:Career OR n:Skill OR n:Resource OR n:LearningPath OR n:PathNode OR n:User
    SET n.name = coalesce(n.name, n.displayName),
        n.displayName = coalesce(n.displayName, n.name)
  `);
}

async function migrate() {
  let mysqlConn;
  let driver;

  try {
    console.log('连接 MySQL...');
    mysqlConn = await mysql.createConnection(MYSQL_CONFIG);

    console.log('连接 Neo4j...');
    driver = neo4j.driver(
      NEO4J_URI,
      neo4j.auth.basic(NEO4J_USER, NEO4J_PASSWORD)
    );
    await driver.verifyConnectivity();

    const session = driver.session({ defaultAccessMode: neo4j.session.WRITE });

    try {
      console.log('创建 Neo4j 约束...');
      await createConstraints(session);

      if (shouldReset) {
        console.log('清空现有图数据...');
        await clearGraph(session);
      }

      const [careers] = await mysqlConn.query(
        'SELECT id, career_name, industry, description, salary_range, demand_trend FROM careers'
      );
      const [skills] = await mysqlConn.query(
        'SELECT id, skill_name, skill_type, category, description, proficiency FROM skills'
      );
      const [resources] = await mysqlConn.query(
        'SELECT id, resource_name, resource_type, description, resource_url FROM resource'
      );
      const [careerSkills] = await mysqlConn.query(
        'SELECT career_id, skill_id, importance, required_proficiency FROM career_skills'
      );
      const [resourceSkillRels] = await mysqlConn.query(
        'SELECT resource_id, skill_id FROM resource_skill_rel'
      );
      let learningPaths = [];
      let pathNodes = [];
      let pathNodeResources = [];
      try { [learningPaths] = await mysqlConn.query('SELECT id, user_id, target_career_id, path_version, status FROM learning_path'); } catch {}
      try { [pathNodes] = await mysqlConn.query('SELECT id, path_id, skill_id, sequence_order, attention_weight, status FROM learning_path_node'); } catch {}
      try { [pathNodeResources] = await mysqlConn.query('SELECT node_id, resource_id, resource_weight, recommended_order, status FROM path_node_resource'); } catch {}

      console.log('写入节点: Career / Skill / Resource / User / LearningPath / PathNode');

      for (const row of careers) await createCareerNode(session, row);
      for (const row of skills) await createSkillNode(session, row);
      for (const row of resources) await createResourceNode(session, row);
      for (const row of learningPaths) await createLearningPathNode(session, row);
      for (const row of pathNodes) await createPathNode(session, row);

      console.log('写入关系: Career-Skill / Skill-Resource / PathNode-Resource / Path顺序');

      for (const row of careerSkills) {
        await session.run(
          `MATCH (c:Career {id: $careerId}), (s:Skill {id: $skillId})
           MERGE (c)-[r:REQUIRES]->(s)
           SET r.importance = $importance,
               r.requiredProficiency = $requiredProficiency`,
          {
            careerId: Number(row.career_id),
            skillId: Number(row.skill_id),
            importance: row.importance,
            requiredProficiency: row.required_proficiency,
          }
        );
      }

      for (const row of resourceSkillRels) {
        await session.run(
          `MATCH (r:Resource {id: $resourceId}), (s:Skill {id: $skillId})
           MERGE (r)-[:TEACHES_SKILL]->(s)
           MERGE (s)-[:HAS_RESOURCE]->(r)`,
          {
            resourceId: Number(row.resource_id),
            skillId: Number(row.skill_id),
          }
        );
      }

      for (const row of pathNodeResources) {
        await session.run(
          `MATCH (n:PathNode {id: $nodeId}), (r:Resource {id: $resourceId})
           MERGE (n)-[rel:RECOMMENDS_RESOURCE]->(r)
           SET rel.resourceWeight = $resourceWeight,
               rel.recommendedOrder = $recommendedOrder,
               rel.status = $status`,
          {
            nodeId: Number(row.node_id),
            resourceId: Number(row.resource_id),
            resourceWeight: row.resource_weight,
            recommendedOrder: row.recommended_order,
            status: row.status,
          }
        );
      }

      await createNextNodeRelations(session);
      await createTcmSpecificRelations(session);
      await normalizeDisplayNames(session);

      console.log('\n迁移完成 ✅');
      console.log(`Career: ${careers.length}`);
      console.log(`Skill: ${skills.length}`);
      console.log(`Resource: ${resources.length}`);
      console.log(`Career-Skill关系: ${careerSkills.length}`);
      console.log(`Resource-Skill关系: ${resourceSkillRels.length}`);
      console.log(`LearningPath: ${learningPaths.length}`);
      console.log(`PathNode: ${pathNodes.length}`);
      console.log(`PathNode-Resource关系: ${pathNodeResources.length}`);
      console.log(`TCM专属语义关系: ${Object.values(TCM_CAREER_RELATIONS).reduce((sum, item) => sum + Object.values(item).reduce((a, b) => a + b.length, 0), 0)}`);

      await session.close();
    } finally {
      await driver.close();
      await mysqlConn.end();
    }
  } catch (error) {
    console.error('迁移失败 ❌', error.message);
    process.exit(1);
  }
}

migrate();
