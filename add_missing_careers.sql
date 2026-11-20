-- 添加缺失的职业数据（职业ID 21-30）
INSERT INTO careers (id,career_name,industry,description,salary_range,demand_trend) VALUES
(21,'算法工程师','互联网/人工智能','负责算法研发、优化和应用','20k-50k','高速增长'),
(22,'算法研究员','人工智能/研究','从事算法研究、论文发表、技术创新','25k-60k','高速增长'),
(23,'大数据工程师','互联网/大数据','负责大数据平台建设、数据处理','18k-40k','高速增长'),
(24,'云计算工程师','互联网/云计算','负责云平台架构、部署和优化','18k-40k','高速增长'),
(25,'区块链工程师','区块链','负责区块链系统开发和智能合约','20k-50k','高速增长'),
(26,'算法工程师/研究员','人工智能','从事算法研究、模型优化、技术创新','25k-60k','高速增长'),
(27,'高级数据分析师','互联网/金融','通过数据挖掘和统计分析为业务决策提供支持','15k-30k','高速增长'),
(28,'机器学习工程师','人工智能','负责机器学习系统开发和模型部署','20k-45k','高速增长'),
(29,'自然语言处理工程师','人工智能','负责NLP算法研发和应用','20k-45k','高速增长'),
(30,'计算机视觉工程师','人工智能','负责CV算法研发和应用','20k-45k','高速增长');

-- 为新增职业添加技能关联
-- 职业21: 算法工程师
INSERT INTO career_skills (career_id,skill_id,importance,required_proficiency) VALUES
(21,7,3,'熟练'),(21,13,3,'熟练'),(21,14,3,'熟练'),(21,12,3,'熟练'),(21,20,2,'掌握');

-- 职业22: 算法研究员
INSERT INTO career_skills (career_id,skill_id,importance,required_proficiency) VALUES
(22,7,3,'熟练'),(22,13,3,'精通'),(22,14,3,'精通'),(22,12,3,'熟练'),(22,20,2,'掌握');

-- 职业23: 大数据工程师
INSERT INTO career_skills (career_id,skill_id,importance,required_proficiency) VALUES
(23,7,3,'熟练'),(23,12,3,'熟练'),(23,8,3,'熟练'),(23,9,3,'熟练'),(23,10,3,'熟练');

-- 职业24: 云计算工程师
INSERT INTO career_skills (career_id,skill_id,importance,required_proficiency) VALUES
(24,10,3,'熟练'),(24,22,3,'熟练'),(24,9,3,'掌握'),(24,8,2,'掌握'),(24,11,2,'掌握');

-- 职业25: 区块链工程师
INSERT INTO career_skills (career_id,skill_id,importance,required_proficiency) VALUES
(25,5,3,'熟练'),(25,24,3,'熟练'),(25,20,3,'熟练'),(25,11,2,'掌握');

-- 职业26: 算法工程师/研究员
INSERT INTO career_skills (career_id,skill_id,importance,required_proficiency) VALUES
(26,7,3,'熟练'),(26,13,3,'精通'),(26,14,3,'精通'),(26,12,3,'熟练'),(26,20,2,'掌握');

-- 职业27: 高级数据分析师
INSERT INTO career_skills (career_id,skill_id,importance,required_proficiency) VALUES
(27,7,3,'熟练'),(27,12,3,'熟练'),(27,8,3,'熟练'),(27,25,3,'熟练'),(27,20,2,'掌握');

-- 职业28: 机器学习工程师
INSERT INTO career_skills (career_id,skill_id,importance,required_proficiency) VALUES
(28,7,3,'熟练'),(28,13,3,'熟练'),(28,14,3,'熟练'),(28,12,3,'熟练'),(28,8,2,'掌握');

-- 职业29: 自然语言处理工程师
INSERT INTO career_skills (career_id,skill_id,importance,required_proficiency) VALUES
(29,7,3,'熟练'),(29,13,3,'熟练'),(29,14,3,'熟练'),(29,12,3,'熟练'),(29,20,2,'掌握');

-- 职业30: 计算机视觉工程师
INSERT INTO career_skills (career_id,skill_id,importance,required_proficiency) VALUES
(30,7,3,'熟练'),(30,13,3,'熟练'),(30,14,3,'熟练'),(30,12,3,'熟练'),(30,20,2,'掌握');

SELECT 'Added careers 21-30 with skills' AS status;
