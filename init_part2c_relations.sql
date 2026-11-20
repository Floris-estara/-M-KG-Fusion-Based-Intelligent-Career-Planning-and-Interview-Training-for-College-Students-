-- Part2c: resource_skill_rel + learning_path + learning_path_node + path_node_resource
SET NAMES utf8mb4;

-- resource_skill_rel（resource_id -> skill_id 一一对应）
INSERT INTO resource_skill_rel (resource_id,skill_id) VALUES
(1,1),(2,1),
(3,2),(4,2),
(5,3),(6,3),
(7,4),(8,4),
(9,5),(10,5),
(11,6),(12,6),
(13,7),(14,7),
(15,8),(16,8),
(17,9),(18,9),
(19,10),(20,10),
(21,11),(22,11),
(23,12),(24,12),
(25,13),(26,13),
(27,14),(28,14),
(29,15),(30,15),
(31,16),(32,16),
(33,17),(34,17),
(35,18),(36,18),
(37,19),(38,19),
(39,20),(40,20),
(41,21),(42,21),
(43,22),(44,22),
(45,23),(46,23),
(47,24),(48,24),
(49,25),(50,25);

-- learning_path（为每个career生成一条示例路径，user_id=1代表管理员示例数据）
INSERT INTO learning_path (id,user_id,target_career_id,path_version,status) VALUES
(1,1,1,1,'规划中'),
(2,1,2,1,'规划中'),
(3,1,3,1,'规划中'),
(4,1,4,1,'规划中'),
(5,1,5,1,'规划中'),
(6,1,6,1,'规划中'),
(7,1,7,1,'规划中'),
(8,1,8,1,'规划中'),
(9,1,9,1,'规划中'),
(10,1,10,1,'规划中');

-- learning_path_node（每条路径对应该职业的关键技能，顺序按重要性）
-- 路径1: 前端开发工程师 -> skill: HTML/CSS(1), JS(2), Vue.js(3)
INSERT INTO learning_path_node (path_id,skill_id,sequence_order,attention_weight,status) VALUES
(1,1,1,1.0,'未开始'),(1,2,2,1.0,'未开始'),(1,3,3,0.9,'未开始'),(1,4,4,0.7,'未开始'),(1,11,5,0.6,'未开始'),
-- 路径2: 后端开发工程师 -> Java(5), SpringBoot(6), MySQL(8)
(2,5,1,1.0,'未开始'),(2,6,2,1.0,'未开始'),(2,8,3,1.0,'未开始'),(2,9,4,0.7,'未开始'),(2,10,5,0.7,'未开始'),(2,11,6,0.6,'未开始'),
-- 路径3: 全栈 -> HTML/CSS(1), JS(2), Vue(3), Java(5), SpringBoot(6), MySQL(8)
(3,1,1,1.0,'未开始'),(3,2,2,1.0,'未开始'),(3,3,3,1.0,'未开始'),(3,5,4,1.0,'未开始'),(3,6,5,1.0,'未开始'),(3,8,6,1.0,'未开始'),
-- 路径4: 数据分析师 -> Python(7), 数据分析(12), MySQL(8), 数据可视化(25)
(4,7,1,1.0,'未开始'),(4,12,2,1.0,'未开始'),(4,8,3,1.0,'未开始'),(4,25,4,1.0,'未开始'),(4,20,5,0.7,'未开始'),
-- 路径5: AI工程师 -> Python(7), 机器学习(13), 深度学习(14), 数据分析(12)
(5,7,1,1.0,'未开始'),(5,13,2,1.0,'未开始'),(5,14,3,1.0,'未开始'),(5,12,4,1.0,'未开始'),(5,8,5,0.7,'未开始'),
-- 路径6: UI/UX设计师 -> Figma(15), UI设计(16), HTML/CSS(1)
(6,15,1,1.0,'未开始'),(6,16,2,1.0,'未开始'),(6,1,3,0.7,'未开始'),(6,19,4,0.7,'未开始'),
-- 路径7: 产品经理 -> 需求分析(17), 项目管理(18), 沟通能力(19), 问题解决(20)
(7,17,1,1.0,'未开始'),(7,18,2,1.0,'未开始'),(7,19,3,1.0,'未开始'),(7,20,4,1.0,'未开始'),
-- 路径8: 测试工程师 -> 自动化测试(21), JS(2), MySQL(8), 问题解决(20)
(8,21,1,1.0,'未开始'),(8,2,2,0.7,'未开始'),(8,8,3,0.7,'未开始'),(8,20,4,1.0,'未开始'),
-- 路径9: 运维工程师 -> Linux(22), Docker(10), Redis(9), MySQL(8)
(9,22,1,1.0,'未开始'),(9,10,2,1.0,'未开始'),(9,9,3,1.0,'未开始'),(9,8,4,0.7,'未开始'),
-- 路径10: 网络安全 -> 网络安全(23), Linux(22), 问题解决(20)
(10,23,1,1.0,'未开始'),(10,22,2,1.0,'未开始'),(10,20,3,1.0,'未开始');

-- path_node_resource（节点对应资源，取skill对应的2条resource）
-- 用子查询自动关联：node_id -> skill_id -> resource_id
INSERT INTO path_node_resource (node_id,resource_id,resource_weight,recommended_order,status)
SELECT
  lpn.id,
  rsr.resource_id,
  CASE rsr.resource_id % 2 WHEN 1 THEN 1.0 ELSE 0.8 END,
  rsr.resource_id % 2 + 1,
  '推荐'
FROM learning_path_node lpn
JOIN resource_skill_rel rsr ON rsr.skill_id = lpn.skill_id;

SET FOREIGN_KEY_CHECKS = 1;
SELECT 'Part2c done: resource_skill_rel/learning_path/node/path_node_resource' AS status;

-- 验证数据
SELECT '=== 数据统计 ===' AS info;
SELECT 'careers' AS tbl, COUNT(*) AS cnt FROM careers
UNION ALL SELECT 'skills', COUNT(*) FROM skills
UNION ALL SELECT 'career_skills', COUNT(*) FROM career_skills
UNION ALL SELECT 'resource', COUNT(*) FROM resource
UNION ALL SELECT 'resource_skill_rel', COUNT(*) FROM resource_skill_rel
UNION ALL SELECT 'learning_path', COUNT(*) FROM learning_path
UNION ALL SELECT 'learning_path_node', COUNT(*) FROM learning_path_node
UNION ALL SELECT 'path_node_resource', COUNT(*) FROM path_node_resource;
