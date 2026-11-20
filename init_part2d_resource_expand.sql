-- ============================================================
-- Part2d: 扩充学习资源 + 自动建立资源技能关联（可重复执行）
-- 说明：
-- 1) 仅插入不存在的 resource_name（避免重复）
-- 2) 通过 skill_name 自动写入 resource_skill_rel
-- ============================================================
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ---------- 扩充资源 ----------
INSERT INTO resource (resource_name,resource_type,description,cover_url,resource_url,upload_user_id,status,validity_start,validity_end)
SELECT t.resource_name,t.resource_type,t.description,t.cover_url,t.resource_url,t.upload_user_id,t.status,t.validity_start,t.validity_end
FROM (
  SELECT 'HTML/CSS 实战布局精讲' AS resource_name,'视频课程' AS resource_type,'从语义化到响应式布局，覆盖Flex/Grid与常见页面拆解' AS description,'' AS cover_url,'https://www.bilibili.com/video/BV1p84y1P7Z5' AS resource_url,1 AS upload_user_id,1 AS status,'2024-01-01' AS validity_start,'2030-12-31' AS validity_end
  UNION ALL SELECT 'JavaScript 进阶与工程化','视频课程','异步编程、模块化、性能优化与工程实践','','https://www.bilibili.com/video/BV1YW411T7GX',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Vue.js 3 组件化项目实战','项目实战','Vue3 + Router + 状态管理，构建完整前端项目','','https://www.bilibili.com/video/BV1Za4y1r7KE',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'React 18 Hooks 实战','视频课程','React18 核心能力、Hooks模式与组件复用','','https://www.bilibili.com/video/BV1wy4y1D7JT',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Java 并发编程核心','视频课程','线程池、锁、并发容器与常见面试题','','https://www.bilibili.com/video/BV1Kb411W75N',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Spring Boot 企业级开发实践','项目实战','接口设计、鉴权、异常处理与部署流程','','https://www.bilibili.com/video/BV1Es4y1q7Bf',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Python 数据分析快速入门','视频课程','Numpy/Pandas 数据清洗与分析','','https://www.bilibili.com/video/BV1Bh411Q7Xk',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'MySQL 索引优化实战','文章教程','索引原理、慢查询分析与SQL优化套路','','https://juejin.cn/post/6844904045708623880',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Redis 缓存设计模式','文章教程','缓存穿透/击穿/雪崩与一致性方案','','https://redis.io/docs/',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Docker 容器化部署从0到1','视频课程','镜像构建、Compose编排、部署最佳实践','','https://www.bilibili.com/video/BV11L411g7U1',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Git 协作开发最佳实践','文档手册','分支策略、Code Review、冲突处理','','https://git-scm.com/book/zh/v2',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '数据分析实战案例集','文章教程','从业务问题到指标体系，再到分析结论输出','','https://juejin.cn/post/6844903677733527566',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '机器学习工程实战路线','视频课程','特征工程、模型训练、评估与上线','','https://www.bilibili.com/video/BV1Pa4y187Qo',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '深度学习入门与项目实践','视频课程','神经网络基础、训练技巧与CV/NLP任务','','https://www.bilibili.com/video/BV1L44y1J7WF',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Figma 高效设计流程','视频课程','组件库、设计系统与协作交付','','https://www.bilibili.com/video/BV1X34y1J7Xh',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'UI 设计规范与可用性','文章教程','配色、排版、可访问性与用户体验原则','','https://www.smashingmagazine.com/',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '需求分析方法论与模板','文章教程','场景拆解、用户故事、验收标准定义','','https://www.atlassian.com/agile/project-management/requirements',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '项目管理实战（敏捷/Scrum）','视频课程','迭代计划、燃尽图、复盘流程','','https://www.bilibili.com/video/BV1Lv411x7em',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '沟通能力：结构化表达训练','视频课程','职场表达、汇报框架、跨团队沟通','','https://www.bilibili.com/video/BV1f44y1s7au',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '问题解决：5Why 与根因分析','文章教程','定位问题、拆解路径、闭环复盘','','https://juejin.cn/post/6866914148590592014',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '自动化测试落地指南','文章教程','单元测试、接口测试、端到端测试实践','','https://martinfowler.com/testing/',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Linux 运维基础与排障','视频课程','服务管理、日志排错、性能诊断','','https://www.bilibili.com/video/BV1aK4y1C7Sq',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '网络安全入门：攻防基础','视频课程','常见漏洞、安全加固与风险意识','','https://www.bilibili.com/video/BV1c4411d7jb',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'C/C++ 工程实践与性能优化','视频课程','内存管理、编译优化、工程调试','','https://www.bilibili.com/video/BV1oW411b7fH',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '数据可视化表达与Dashboard','视频课程','图表设计、故事化表达、可视化误区','','https://www.bilibili.com/video/BV1Bh411Q7Xk',1,1,'2024-01-01','2030-12-31'
) AS t
WHERE NOT EXISTS (
  SELECT 1 FROM resource r WHERE r.resource_name = t.`resource_name`
);

-- ---------- 资源-技能关联（按 skill_name 自动匹配） ----------
-- HTML/CSS
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='HTML/CSS'
WHERE r.resource_name='HTML/CSS 实战布局精讲'
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

-- JavaScript
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='JavaScript'
WHERE r.resource_name IN ('JavaScript 进阶与工程化')
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

-- Vue.js
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='Vue.js'
WHERE r.resource_name='Vue.js 3 组件化项目实战'
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

-- React
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='React'
WHERE r.resource_name='React 18 Hooks 实战'
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

-- Java
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='Java'
WHERE r.resource_name IN ('Java 并发编程核心','Spring Boot 企业级开发实践')
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

-- Spring Boot
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='Spring Boot'
WHERE r.resource_name='Spring Boot 企业级开发实践'
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

-- Python
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='Python'
WHERE r.resource_name IN ('Python 数据分析快速入门','机器学习工程实战路线','深度学习入门与项目实践')
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

-- MySQL
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='MySQL'
WHERE r.resource_name='MySQL 索引优化实战'
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

-- Redis
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='Redis'
WHERE r.resource_name='Redis 缓存设计模式'
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

-- Docker
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='Docker'
WHERE r.resource_name='Docker 容器化部署从0到1'
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

-- Git
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='Git'
WHERE r.resource_name='Git 协作开发最佳实践'
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

-- 数据分析
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='数据分析'
WHERE r.resource_name IN ('Python 数据分析快速入门','数据分析实战案例集','数据可视化表达与Dashboard')
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

-- 机器学习
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='机器学习'
WHERE r.resource_name IN ('机器学习工程实战路线','深度学习入门与项目实践')
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

-- 深度学习
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='深度学习'
WHERE r.resource_name='深度学习入门与项目实践'
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

-- Figma
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='Figma'
WHERE r.resource_name='Figma 高效设计流程'
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

-- UI设计
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='UI设计'
WHERE r.resource_name IN ('UI 设计规范与可用性','Figma 高效设计流程')
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

-- 需求分析
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='需求分析'
WHERE r.resource_name='需求分析方法论与模板'
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

-- 项目管理
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='项目管理'
WHERE r.resource_name IN ('项目管理实战（敏捷/Scrum）','需求分析方法论与模板')
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

-- 沟通能力
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='沟通能力'
WHERE r.resource_name IN ('沟通能力：结构化表达训练','需求分析方法论与模板')
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

-- 问题解决
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='问题解决'
WHERE r.resource_name IN ('问题解决：5Why 与根因分析','自动化测试落地指南')
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

-- 自动化测试
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='自动化测试'
WHERE r.resource_name='自动化测试落地指南'
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

-- Linux运维
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='Linux运维'
WHERE r.resource_name IN ('Linux 运维基础与排障','Docker 容器化部署从0到1')
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

-- 网络安全
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='网络安全'
WHERE r.resource_name='网络安全入门：攻防基础'
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

-- C/C++
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='C/C++'
WHERE r.resource_name='C/C++ 工程实践与性能优化'
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

-- 数据可视化
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id FROM resource r JOIN skills s ON s.skill_name='数据可视化'
WHERE r.resource_name='数据可视化表达与Dashboard'
  AND NOT EXISTS (SELECT 1 FROM resource_skill_rel x WHERE x.resource_id=r.id AND x.skill_id=s.id);

SET FOREIGN_KEY_CHECKS = 1;

SELECT 'Part2d done: resource expanded + relation bound' AS status;
