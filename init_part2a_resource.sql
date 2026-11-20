-- Part2a: resource表（50条）
SET NAMES utf8mb4;
INSERT INTO resource (id,resource_name,resource_type,description,cover_url,resource_url,upload_user_id,status,validity_start,validity_end) VALUES
(1,'HTML5+CSS3零基础入门','视频课程','B站高分HTML+CSS入门课','','https://www.bilibili.com/video/BV1p84y1P7Z5',1,1,'2024-01-01','2025-12-31'),
(2,'CSS Flex与Grid布局指南','文章教程','掘金精品，图解Flex和Grid布局','','https://juejin.cn/post/6866914148590592014',1,1,'2024-01-01','2025-12-31'),
(3,'JavaScript ES6+完整教程','视频课程','现代JS全面讲解，异步/模块/Proxy特性','','https://www.bilibili.com/video/BV1YW411T7GX',1,1,'2024-01-01','2025-12-31'),
(4,'JS高频面试题100道','文章教程','掘金整理JS高频面试题含详细答案','','https://juejin.cn/post/6844903894589153287',1,1,'2024-01-01','2025-12-31'),
(5,'Vue3从入门到实战','视频课程','Composition API、Pinia、Vue Router全套','','https://www.bilibili.com/video/BV1Za4y1r7KE',1,1,'2024-01-01','2025-12-31'),
(6,'Vue3官方中文文档','文档手册','Vue3官方权威参考文档','','https://cn.vuejs.org/guide/introduction.html',1,1,'2024-01-01','2025-12-31'),
(7,'React18完整开发教程','视频课程','Hooks/Redux/React Router配合TypeScript','','https://www.bilibili.com/video/BV1wy4y1D7JT',1,1,'2024-01-01','2025-12-31'),
(8,'React官方中文文档','文档手册','React18官方文档含新特性详解','','https://zh-hans.react.dev/learn',1,1,'2024-01-01','2025-12-31'),
(9,'Java SE核心技术精讲','视频课程','面向对象/集合/IO/多线程系统讲解','','https://www.bilibili.com/video/BV1Kb411W75N',1,1,'2024-01-01','2025-12-31'),
(10,'Java基础面试题大全','文章教程','Java基础高频面试题含代码示例','','https://juejin.cn/post/6844903919655043079',1,1,'2024-01-01','2025-12-31'),
(11,'Spring Boot3企业级开发','视频课程','整合MyBatis/Redis/JWT/Docker技术栈','','https://www.bilibili.com/video/BV1Es4y1q7Bf',1,1,'2024-01-01','2025-12-31'),
(12,'Spring Boot官方参考文档','文档手册','Spring Boot官方文档最新版本说明','','https://spring.io/projects/spring-boot',1,1,'2024-01-01','2025-12-31'),
(13,'Python编程入门到精通','视频课程','零基础学Python，语法/爬虫/数据分析','','https://www.bilibili.com/video/BV1wD4y1o7AS',1,1,'2024-01-01','2025-12-31'),
(14,'Python官方中文文档','文档手册','Python3官方权威文档','','https://docs.python.org/zh-cn/3/',1,1,'2024-01-01','2025-12-31'),
(15,'MySQL从入门到优化','视频课程','SQL语法/索引优化/事务/主从复制','','https://www.bilibili.com/video/BV1iq4y1u7vj',1,1,'2024-01-01','2025-12-31'),
(16,'MySQL高频面试题精选','文章教程','掘金MySQL高频面试题及优化技巧','','https://juejin.cn/post/6844904045708623880',1,1,'2024-01-01','2025-12-31'),
(17,'Redis核心技术与实战','视频课程','数据结构/持久化/集群/缓存设计模式','','https://www.bilibili.com/video/BV1cr4y1671t',1,1,'2024-01-01','2025-12-31'),
(18,'Redis官方文档','文档手册','Redis官方命令文档及使用指南','','https://redis.io/docs/',1,1,'2024-01-01','2025-12-31'),
(19,'Docker与Kubernetes实战','视频课程','容器化/Dockerfile/Compose/K8s集群','','https://www.bilibili.com/video/BV11L411g7U1',1,1,'2024-01-01','2025-12-31'),
(20,'Docker官方文档','文档手册','Docker官方文档含最佳实践指南','','https://docs.docker.com/',1,1,'2024-01-01','2025-12-31'),
(21,'Git从入门到精通','视频课程','Git基础/分支管理/团队协作/Github','','https://www.bilibili.com/video/BV1pX4y1S7Dq',1,1,'2024-01-01','2025-12-31'),
(22,'Pro Git中文版','文档手册','Git权威参考书籍免费在线阅读','','https://git-scm.com/book/zh/v2',1,1,'2024-01-01','2025-12-31'),
(23,'数据分析与可视化实战','视频课程','Pandas/NumPy/Matplotlib数据处理','','https://www.bilibili.com/video/BV1Bh411Q7Xk',1,1,'2024-01-01','2025-12-31'),
(24,'数据分析入门指南','文章教程','掘金数据分析学习路径及工具推荐','','https://juejin.cn/post/6844903677733527566',1,1,'2024-01-01','2025-12-31'),
(25,'机器学习实战Python版','视频课程','sklearn/TensorFlow/神经网络实战','','https://www.bilibili.com/video/BV1Pa4y187Qo',1,1,'2024-01-01','2025-12-31');

SELECT 'Part2a done: resource 1-25' AS status;
