-- ============================================================
-- Part2e: 再扩充50条学习资源 + 自动关联技能（可重复执行）
-- ============================================================
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ---------- 插入50条资源（按resource_name去重） ----------
INSERT INTO resource (resource_name,resource_type,description,cover_url,resource_url,upload_user_id,status,validity_start,validity_end)
SELECT t.resource_name,t.resource_type,t.description,t.cover_url,t.resource_url,t.upload_user_id,t.status,t.validity_start,t.validity_end
FROM (
  SELECT 'HTML/CSS 组件化页面开发' AS resource_name,'视频课程' AS resource_type,'组件化页面拆分与样式复用实践' AS description,'' AS cover_url,'https://www.bilibili.com/video/BV1p84y1P7Z5' AS resource_url,1 AS upload_user_id,1 AS status,'2024-01-01' AS validity_start,'2030-12-31' AS validity_end
  UNION ALL SELECT 'CSS 动画与交互细节','文章教程','过渡动画、关键帧与性能优化','','https://juejin.cn/post/6866914148590592014',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'JavaScript 异步编程全解','视频课程','Promise/async/await与并发控制','','https://www.bilibili.com/video/BV1YW411T7GX',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'JavaScript 性能优化手册','文档手册','渲染、内存、事件循环优化','','https://developer.mozilla.org/zh-CN/docs/Web/JavaScript',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Vue.js 路由与状态管理','视频课程','Vue Router + 状态管理项目实践','','https://www.bilibili.com/video/BV1Za4y1r7KE',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Vue.js 组件设计模式','文章教程','高复用组件与可维护架构','','https://cn.vuejs.org/guide/introduction.html',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'React 状态管理进阶','视频课程','Context与现代状态管理实践','','https://www.bilibili.com/video/BV1wy4y1D7JT',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'React 性能调优实战','文章教程','memo、懒加载与渲染优化','','https://zh-hans.react.dev/learn',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Java 面向对象设计实践','视频课程','类设计、抽象与重构技巧','','https://www.bilibili.com/video/BV1Kb411W75N',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Java 集合与IO深度解析','文章教程','常见集合源码与IO模型','','https://juejin.cn/post/6844903919655043079',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Spring Boot 接口设计规范','文章教程','RESTful设计、参数校验、异常处理','','https://spring.io/projects/spring-boot',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Spring Boot 安全与鉴权','视频课程','JWT鉴权与权限控制落地','','https://www.bilibili.com/video/BV1Es4y1q7Bf',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Python 自动化脚本开发','视频课程','文件处理、接口请求与数据处理','','https://www.bilibili.com/video/BV1wD4y1o7AS',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Python 面向对象与工程化','文章教程','包管理、日志与项目结构','','https://docs.python.org/zh-cn/3/',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'MySQL 事务与锁机制','视频课程','隔离级别、死锁与并发控制','','https://www.bilibili.com/video/BV1iq4y1u7vj',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'MySQL 索引选型与调优','文章教程','联合索引、覆盖索引与执行计划','','https://juejin.cn/post/6844904045708623880',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Redis 数据结构与场景','视频课程','String/Hash/ZSet典型业务场景','','https://www.bilibili.com/video/BV1cr4y1671t',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Redis 高可用与集群','文档手册','主从、哨兵与集群部署原则','','https://redis.io/docs/',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Docker 镜像瘦身实战','文章教程','多阶段构建与镜像安全','','https://docs.docker.com/',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Docker Compose 部署实战','视频课程','多服务编排与环境隔离','','https://www.bilibili.com/video/BV11L411g7U1',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Git 分支管理规范','文档手册','Git Flow与团队协作规则','','https://git-scm.com/book/zh/v2',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Git 冲突处理与回滚','文章教程','冲突解决与安全回滚策略','','https://www.atlassian.com/git/tutorials',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '数据分析指标体系搭建','文章教程','业务指标分层与漏斗分析','','https://juejin.cn/post/6844903677733527566',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '数据分析 SQL 实战','视频课程','从业务问题到SQL实现','','https://www.bilibili.com/video/BV1Bh411Q7Xk',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '机器学习特征工程实践','视频课程','特征构造、选择与评估','','https://www.bilibili.com/video/BV1Pa4y187Qo',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '机器学习模型评估指南','文章教程','准确率、召回率、AUC解释','','https://scikit-learn.org/stable/',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '深度学习网络结构入门','视频课程','CNN/RNN/Transformer基础','','https://www.bilibili.com/video/BV1L44y1J7WF',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '深度学习训练技巧','文章教程','学习率策略、正则化与调参','','https://pytorch.org/tutorials/',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Figma 设计系统搭建','视频课程','组件库、变量与团队协作','','https://www.bilibili.com/video/BV1X34y1J7Xh',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Figma 原型与交互','文章教程','高保真原型与交互逻辑','','https://www.figma.com/',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'UI 设计规范速查','文档手册','布局、配色、字体与一致性规范','','https://www.nngroup.com/',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'UI 可访问性设计指南','文章教程','对比度、可读性与无障碍原则','','https://www.smashingmagazine.com/',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '需求分析访谈技巧','视频课程','用户访谈、需求拆解与澄清','','https://www.atlassian.com/agile/project-management/requirements',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '需求文档编写模板实战','文章教程','PRD结构与评审流程','','https://www.productplan.com/glossary/product-requirements-document/',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '项目管理里程碑规划','视频课程','范围、进度、风险与里程碑','','https://www.bilibili.com/video/BV1Lv411x7em',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '项目管理风险控制方法','文章教程','风险识别、评估与应对','','https://www.pmi.org/',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '沟通能力：高效汇报技巧','视频课程','汇报结构、结论先行与说服技巧','','https://www.bilibili.com/video/BV1f44y1s7au',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '沟通能力：跨团队协作','文章教程','冲突处理与协作机制','','https://hbr.org/',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '问题解决：结构化思维','视频课程','MECE、假设驱动与拆解框架','','https://www.bilibili.com/video/BV1oW411b7fH',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '问题解决：故障排查路径','文章教程','从现象到根因的排障方法','','https://martinfowler.com/',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '自动化测试框架入门','视频课程','测试分层与自动化策略','','https://www.bilibili.com/video/BV1aK4y1C7Sq',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '自动化测试 CI/CD 集成','文章教程','测试流水线与质量门禁','','https://martinfowler.com/testing/',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Linux 系统管理基础','视频课程','用户权限、进程管理、网络诊断','','https://www.bilibili.com/video/BV1aK4y1C7Sq',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'Linux 性能调优指南','文章教程','CPU/内存/IO定位与优化','','https://www.kernel.org/doc/html/latest/admin-guide/',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '网络安全防护基础','视频课程','安全基线、漏洞扫描与防护','','https://www.bilibili.com/video/BV1c4411d7jb',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '网络安全事件响应流程','文章教程','应急响应、取证与复盘','','https://owasp.org/',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'C/C++ 现代工程开发','视频课程','CMake、调试、代码规范','','https://www.bilibili.com/video/BV1oW411b7fH',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT 'C/C++ 内存与性能优化','文章教程','内存模型、缓存命中与优化','','https://en.cppreference.com/w/',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '数据可视化图表设计','视频课程','图表选型与信息表达','','https://www.bilibili.com/video/BV1Bh411Q7Xk',1,1,'2024-01-01','2030-12-31'
  UNION ALL SELECT '数据可视化 Dashboard 实战','项目实战','从指标到可视化看板落地','','https://observablehq.com/',1,1,'2024-01-01','2030-12-31'
) t
WHERE NOT EXISTS (
  SELECT 1 FROM resource r WHERE r.resource_name = t.resource_name
);

-- ---------- 自动建立资源-技能关联 ----------
INSERT INTO resource_skill_rel(resource_id, skill_id)
SELECT r.id, s.id
FROM resource r
JOIN (
  SELECT 'HTML/CSS 组件化页面开发' AS resource_name, 'HTML/CSS' AS skill_name
  UNION ALL SELECT 'CSS 动画与交互细节','HTML/CSS'
  UNION ALL SELECT 'JavaScript 异步编程全解','JavaScript'
  UNION ALL SELECT 'JavaScript 性能优化手册','JavaScript'
  UNION ALL SELECT 'Vue.js 路由与状态管理','Vue.js'
  UNION ALL SELECT 'Vue.js 组件设计模式','Vue.js'
  UNION ALL SELECT 'React 状态管理进阶','React'
  UNION ALL SELECT 'React 性能调优实战','React'
  UNION ALL SELECT 'Java 面向对象设计实践','Java'
  UNION ALL SELECT 'Java 集合与IO深度解析','Java'
  UNION ALL SELECT 'Spring Boot 接口设计规范','Spring Boot'
  UNION ALL SELECT 'Spring Boot 安全与鉴权','Spring Boot'
  UNION ALL SELECT 'Python 自动化脚本开发','Python'
  UNION ALL SELECT 'Python 面向对象与工程化','Python'
  UNION ALL SELECT 'MySQL 事务与锁机制','MySQL'
  UNION ALL SELECT 'MySQL 索引选型与调优','MySQL'
  UNION ALL SELECT 'Redis 数据结构与场景','Redis'
  UNION ALL SELECT 'Redis 高可用与集群','Redis'
  UNION ALL SELECT 'Docker 镜像瘦身实战','Docker'
  UNION ALL SELECT 'Docker Compose 部署实战','Docker'
  UNION ALL SELECT 'Git 分支管理规范','Git'
  UNION ALL SELECT 'Git 冲突处理与回滚','Git'
  UNION ALL SELECT '数据分析指标体系搭建','数据分析'
  UNION ALL SELECT '数据分析 SQL 实战','数据分析'
  UNION ALL SELECT '机器学习特征工程实践','机器学习'
  UNION ALL SELECT '机器学习模型评估指南','机器学习'
  UNION ALL SELECT '深度学习网络结构入门','深度学习'
  UNION ALL SELECT '深度学习训练技巧','深度学习'
  UNION ALL SELECT 'Figma 设计系统搭建','Figma'
  UNION ALL SELECT 'Figma 原型与交互','Figma'
  UNION ALL SELECT 'UI 设计规范速查','UI设计'
  UNION ALL SELECT 'UI 可访问性设计指南','UI设计'
  UNION ALL SELECT '需求分析访谈技巧','需求分析'
  UNION ALL SELECT '需求文档编写模板实战','需求分析'
  UNION ALL SELECT '项目管理里程碑规划','项目管理'
  UNION ALL SELECT '项目管理风险控制方法','项目管理'
  UNION ALL SELECT '沟通能力：高效汇报技巧','沟通能力'
  UNION ALL SELECT '沟通能力：跨团队协作','沟通能力'
  UNION ALL SELECT '问题解决：结构化思维','问题解决'
  UNION ALL SELECT '问题解决：故障排查路径','问题解决'
  UNION ALL SELECT '自动化测试框架入门','自动化测试'
  UNION ALL SELECT '自动化测试 CI/CD 集成','自动化测试'
  UNION ALL SELECT 'Linux 系统管理基础','Linux运维'
  UNION ALL SELECT 'Linux 性能调优指南','Linux运维'
  UNION ALL SELECT '网络安全防护基础','网络安全'
  UNION ALL SELECT '网络安全事件响应流程','网络安全'
  UNION ALL SELECT 'C/C++ 现代工程开发','C/C++'
  UNION ALL SELECT 'C/C++ 内存与性能优化','C/C++'
  UNION ALL SELECT '数据可视化图表设计','数据可视化'
  UNION ALL SELECT '数据可视化 Dashboard 实战','数据可视化'
) m ON m.resource_name = r.resource_name
JOIN skills s ON s.skill_name = m.skill_name
WHERE NOT EXISTS (
  SELECT 1 FROM resource_skill_rel x WHERE x.resource_id = r.id AND x.skill_id = s.id
);

SET FOREIGN_KEY_CHECKS = 1;
SELECT 'Part2e done: +50 resources' AS status;
