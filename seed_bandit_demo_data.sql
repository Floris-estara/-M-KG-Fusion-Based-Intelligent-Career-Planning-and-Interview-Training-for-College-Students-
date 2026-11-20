-- ================================================================
-- 第二步：插入 Bandit 演示数据（先执行 db_patch_bandit.sql）
-- ================================================================

-- 策略统计
INSERT INTO unified_policy_stat (policy_arm,pull_count,avg_reward) VALUES
('skill_first',42,0.612),('project_first',67,0.784),('review_first',28,0.651)
ON DUPLICATE KEY UPDATE pull_count=VALUES(pull_count), avg_reward=VALUES(avg_reward);

-- 特征快照
DELETE FROM unified_feature_snapshot WHERE user_id IN (1,2,3) AND model_name='deepseek-chat';
INSERT INTO unified_feature_snapshot(user_id,career_name,dim_scores_json,assessment_text,ability_tags_json,trace_count,model_provider,model_name,created_at) VALUES
(1,'后端开发工程师','[65,58,72,61,70]','具备基本Java开发能力，算法薄弱','["Java","Spring","算法"]',8,'deepseek','deepseek-chat',DATE_SUB(NOW(),INTERVAL 28 DAY)),
(1,'后端开发工程师','[72,62,75,65,74]','完成Spring Boot项目，缺乏微服务经验','["Java","Spring Boot","MySQL"]',21,'deepseek','deepseek-chat',DATE_SUB(NOW(),INTERVAL 21 DAY)),
(1,'后端开发工程师','[79,68,78,70,79]','掌握微服务基础，仍需加强系统设计','["Spring Cloud","Redis","MySQL"]',38,'deepseek','deepseek-chat',DATE_SUB(NOW(),INTERVAL 14 DAY)),
(1,'后端开发工程师','[85,72,82,75,83]','系统设计能力显著提升','["Spring Cloud","系统设计","微服务"]',55,'deepseek','deepseek-chat',DATE_SUB(NOW(),INTERVAL 7 DAY)),
(2,'数据分析师','[60,55,68,58,65]','Python入门，缺乏数据处理经验','["Python","统计学","Excel"]',5,'deepseek','deepseek-chat',DATE_SUB(NOW(),INTERVAL 25 DAY)),
(2,'数据分析师','[68,60,74,62,72]','完成Pandas基础，有小型项目','["Python","Pandas","数据清洗"]',18,'deepseek','deepseek-chat',DATE_SUB(NOW(),INTERVAL 18 DAY)),
(2,'数据分析师','[76,65,79,67,78]','能独立完成数据分析报告','["Pandas","Matplotlib","SQL"]',34,'deepseek','deepseek-chat',DATE_SUB(NOW(),INTERVAL 11 DAY)),
(3,'产品经理','[55,78,72,75,62]','沟通能力强，缺乏原型设计','["沟通协作","用户调研","需求分析"]',12,'deepseek','deepseek-chat',DATE_SUB(NOW(),INTERVAL 22 DAY)),
(3,'产品经理','[60,82,76,78,67]','原型设计能力提升，完成PRD','["原型设计","PRD","Axure"]',26,'deepseek','deepseek-chat',DATE_SUB(NOW(),INTERVAL 12 DAY));

-- 决策日志
INSERT INTO unified_decision_log(user_id,feature_snapshot_id,decision_version,career_type,ahp_match_score,recommended_top_skill,base_reward,enhanced_reward,policy_arm,policy_reward,observed_reward,feedback_applied,decision_json,created_at) VALUES
(1,(SELECT id FROM unified_feature_snapshot WHERE user_id=1 AND model_name='deepseek-chat' ORDER BY id LIMIT 1 OFFSET 0),'v1.3-bandit-feedback','开发类',64.50,'Java基础',      52.00,55.60,'skill_first',  0.521,0.540,1,'{"policyArm":"skill_first"}',  DATE_SUB(NOW(),INTERVAL 28 DAY)),
(1,(SELECT id FROM unified_feature_snapshot WHERE user_id=1 AND model_name='deepseek-chat' ORDER BY id LIMIT 1 OFFSET 1),'v1.3-bandit-feedback','开发类',71.20,'Spring Boot实战',61.00,65.20,'project_first',0.742,0.780,1,'{"policyArm":"project_first"}',DATE_SUB(NOW(),INTERVAL 21 DAY)),
(1,(SELECT id FROM unified_feature_snapshot WHERE user_id=1 AND model_name='deepseek-chat' ORDER BY id LIMIT 1 OFFSET 2),'v1.3-bandit-feedback','开发类',78.40,'微服务实战',    68.00,71.80,'project_first',0.798,0.820,1,'{"policyArm":"project_first"}',DATE_SUB(NOW(),INTERVAL 14 DAY)),
(1,(SELECT id FROM unified_feature_snapshot WHERE user_id=1 AND model_name='deepseek-chat' ORDER BY id LIMIT 1 OFFSET 3),'v1.3-bandit-feedback','开发类',84.10,'系统设计与架构',74.00,77.40,'project_first',0.831,0.860,1,'{"policyArm":"project_first"}',DATE_SUB(NOW(),INTERVAL 7 DAY)),
(2,(SELECT id FROM unified_feature_snapshot WHERE user_id=2 AND model_name='deepseek-chat' ORDER BY id LIMIT 1 OFFSET 0),'v1.3-bandit-feedback','数据类',59.80,'Python基础',    48.00,51.20,'skill_first',  0.498,0.510,1,'{"policyArm":"skill_first"}',  DATE_SUB(NOW(),INTERVAL 25 DAY)),
(2,(SELECT id FROM unified_feature_snapshot WHERE user_id=2 AND model_name='deepseek-chat' ORDER BY id LIMIT 1 OFFSET 1),'v1.3-bandit-feedback','数据类',67.30,'Pandas处理',    57.00,60.10,'review_first', 0.638,0.650,1,'{"policyArm":"review_first"}', DATE_SUB(NOW(),INTERVAL 18 DAY)),
(2,(SELECT id FROM unified_feature_snapshot WHERE user_id=2 AND model_name='deepseek-chat' ORDER BY id LIMIT 1 OFFSET 2),'v1.3-bandit-feedback','数据类',75.60,'SQL分析实战',   65.00,68.80,'project_first',0.768,0.790,1,'{"policyArm":"project_first"}',DATE_SUB(NOW(),INTERVAL 11 DAY)),
(3,(SELECT id FROM unified_feature_snapshot WHERE user_id=3 AND model_name='deepseek-chat' ORDER BY id LIMIT 1 OFFSET 0),'v1.3-bandit-feedback','管理类',72.40,'用户调研方法论',60.00,63.50,'review_first', 0.661,0.670,1,'{"policyArm":"review_first"}', DATE_SUB(NOW(),INTERVAL 22 DAY)),
(3,(SELECT id FROM unified_feature_snapshot WHERE user_id=3 AND model_name='deepseek-chat' ORDER BY id LIMIT 1 OFFSET 1),'v1.3-bandit-feedback','管理类',79.20,'PRD与原型实战', 67.00,70.20,'project_first',0.786,0.800,1,'{"policyArm":"project_first"}',DATE_SUB(NOW(),INTERVAL 12 DAY));

-- 学习轨迹（绑定决策）
INSERT INTO learning_trace(user_id,plan_id,decision_log_id,decision_version,task_title,event_type,progress,status,resource_url,meta_json,created_at)
SELECT 1,1,d.id,'v1.3-bandit-feedback','Java基础语法','start',20,0,'/res/java','{}',DATE_SUB(NOW(),INTERVAL 27 DAY) FROM unified_decision_log d WHERE d.user_id=1 AND d.policy_arm='skill_first' ORDER BY d.id LIMIT 1;
INSERT INTO learning_trace(user_id,plan_id,decision_log_id,decision_version,task_title,event_type,progress,status,resource_url,meta_json,created_at)
SELECT 1,1,d.id,'v1.3-bandit-feedback','Java基础语法','complete',100,1,'/res/java','{}',DATE_SUB(NOW(),INTERVAL 25 DAY) FROM unified_decision_log d WHERE d.user_id=1 AND d.policy_arm='skill_first' ORDER BY d.id LIMIT 1;
INSERT INTO learning_trace(user_id,plan_id,decision_log_id,decision_version,task_title,event_type,progress,status,resource_url,meta_json,created_at)
SELECT 1,1,d.id,'v1.3-bandit-feedback','Spring Boot实战','complete',100,1,'/res/springboot','{}',DATE_SUB(NOW(),INTERVAL 18 DAY) FROM unified_decision_log d WHERE d.user_id=1 AND d.policy_arm='project_first' ORDER BY d.id LIMIT 1 OFFSET 0;
INSERT INTO learning_trace(user_id,plan_id,decision_log_id,decision_version,task_title,event_type,progress,status,resource_url,meta_json,created_at)
SELECT 1,1,d.id,'v1.3-bandit-feedback','RESTful API设计','complete',100,1,'/res/restful','{}',DATE_SUB(NOW(),INTERVAL 17 DAY) FROM unified_decision_log d WHERE d.user_id=1 AND d.policy_arm='project_first' ORDER BY d.id LIMIT 1 OFFSET 0;
INSERT INTO learning_trace(user_id,plan_id,decision_log_id,decision_version,task_title,event_type,progress,status,resource_url,meta_json,created_at)
SELECT 1,1,d.id,'v1.3-bandit-feedback','Spring Cloud微服务','complete',100,1,'/res/spring-cloud','{}',DATE_SUB(NOW(),INTERVAL 11 DAY) FROM unified_decision_log d WHERE d.user_id=1 AND d.policy_arm='project_first' ORDER BY d.id LIMIT 1 OFFSET 1;
INSERT INTO learning_trace(user_id,plan_id,decision_log_id,decision_version,task_title,event_type,progress,status,resource_url,meta_json,created_at)
SELECT 1,1,d.id,'v1.3-bandit-feedback','Redis缓存设计','complete',100,1,'/res/redis','{}',DATE_SUB(NOW(),INTERVAL 10 DAY) FROM unified_decision_log d WHERE d.user_id=1 AND d.policy_arm='project_first' ORDER BY d.id LIMIT 1 OFFSET 1;
INSERT INTO learning_trace(user_id,plan_id,decision_log_id,decision_version,task_title,event_type,progress,status,resource_url,meta_json,created_at)
SELECT 2,2,d.id,'v1.3-bandit-feedback','Python基础入门','complete',100,1,'/res/python','{}',DATE_SUB(NOW(),INTERVAL 23 DAY) FROM unified_decision_log d WHERE d.user_id=2 AND d.policy_arm='skill_first' ORDER BY d.id LIMIT 1;
INSERT INTO learning_trace(user_id,plan_id,decision_log_id,decision_version,task_title,event_type,progress,status,resource_url,meta_json,created_at)
SELECT 2,2,d.id,'v1.3-bandit-feedback','Pandas数据清洗','complete',100,1,'/res/pandas','{}',DATE_SUB(NOW(),INTERVAL 15 DAY) FROM unified_decision_log d WHERE d.user_id=2 AND d.policy_arm='review_first' ORDER BY d.id LIMIT 1;
INSERT INTO learning_trace(user_id,plan_id,decision_log_id,decision_version,task_title,event_type,progress,status,resource_url,meta_json,created_at)
SELECT 2,2,d.id,'v1.3-bandit-feedback','SQL数据分析实战','complete',100,1,'/res/sql','{}',DATE_SUB(NOW(),INTERVAL 9 DAY) FROM unified_decision_log d WHERE d.user_id=2 AND d.policy_arm='project_first' ORDER BY d.id LIMIT 1;
INSERT INTO learning_trace(user_id,plan_id,decision_log_id,decision_version,task_title,event_type,progress,status,resource_url,meta_json,created_at)
SELECT 2,2,d.id,'v1.3-bandit-feedback','数据可视化项目','complete',100,1,'/res/viz','{}',DATE_SUB(NOW(),INTERVAL 8 DAY) FROM unified_decision_log d WHERE d.user_id=2 AND d.policy_arm='project_first' ORDER BY d.id LIMIT 1;
INSERT INTO learning_trace(user_id,plan_id,decision_log_id,decision_version,task_title,event_type,progress,status,resource_url,meta_json,created_at)
SELECT 3,3,d.id,'v1.3-bandit-feedback','用户调研方法论','complete',100,1,'/res/ux','{}',DATE_SUB(NOW(),INTERVAL 20 DAY) FROM unified_decision_log d WHERE d.user_id=3 AND d.policy_arm='review_first' ORDER BY d.id LIMIT 1;
INSERT INTO learning_trace(user_id,plan_id,decision_log_id,decision_version,task_title,event_type,progress,status,resource_url,meta_json,created_at)
SELECT 3,3,d.id,'v1.3-bandit-feedback','Axure原型设计','complete',100,1,'/res/axure','{}',DATE_SUB(NOW(),INTERVAL 10 DAY) FROM unified_decision_log d WHERE d.user_id=3 AND d.policy_arm='project_first' ORDER BY d.id LIMIT 1;
INSERT INTO learning_trace(user_id,plan_id,decision_log_id,decision_version,task_title,event_type,progress,status,resource_url,meta_json,created_at)
SELECT 3,3,d.id,'v1.3-bandit-feedback','PRD文档写作','complete',100,1,'/res/prd','{}',DATE_SUB(NOW(),INTERVAL 9 DAY) FROM unified_decision_log d WHERE d.user_id=3 AND d.policy_arm='project_first' ORDER BY d.id LIMIT 1;
