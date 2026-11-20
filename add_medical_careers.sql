-- 医学相关职业与技能补充（KG 1.0）
-- 执行后可重新运行：npm run migrate:kg

SET NAMES utf8mb4;

-- 1) 新增医学职业（ID: 31-36）
INSERT INTO careers (id, career_name, industry, description, salary_range, demand_trend) VALUES
(31, '临床医生', '医疗健康', '负责患者诊疗、病情评估与治疗方案制定', '12k-35k', '稳定增长'),
(32, '口腔医生', '医疗健康', '负责口腔疾病诊疗、修复与预防保健', '15k-40k', '稳定增长'),
(33, '药剂师', '医疗健康', '负责处方审核、用药指导与药品管理', '8k-20k', '稳定增长'),
(34, '医学检验技师', '医疗健康', '负责检验样本处理、实验检测与结果分析', '8k-18k', '稳定增长'),
(35, '医学影像诊断医师', '医疗健康', '负责医学影像判读与辅助诊断', '15k-35k', '稳定增长'),
(36, '康复治疗师', '医疗健康', '负责康复评估与治疗训练方案实施', '8k-20k', '高速增长')
ON DUPLICATE KEY UPDATE
career_name = VALUES(career_name),
industry = VALUES(industry),
description = VALUES(description),
salary_range = VALUES(salary_range),
demand_trend = VALUES(demand_trend);

-- 2) 新增医学技能（ID: 26-35）
INSERT INTO skills (id, skill_name, skill_type, category, description, proficiency) VALUES
(26, '医学基础', '0', '医学核心', '掌握解剖、生理、病理等基础医学知识', '熟练'),
(27, '临床诊断', '0', '医学核心', '根据症状体征和检查结果进行临床诊断', '熟练'),
(28, '医学影像判读', '0', '医学影像', '能够判读X线、CT、MRI等影像资料', '掌握'),
(29, '医学检验技术', '0', '医学检验', '熟悉常见检验项目与实验流程', '熟练'),
(30, '药学与处方审核', '0', '药学', '开展处方审核、药物相互作用与用药管理', '熟练'),
(31, '医患沟通', '1', '通用能力', '与患者及家属进行有效沟通和宣教', '熟练'),
(32, '电子病历与医疗信息化', '0', '医疗信息化', '使用电子病历系统进行病历记录与管理', '掌握'),
(33, '急救与应急处理', '0', '临床技能', '具备突发情况应急处置与基础急救能力', '掌握'),
(34, '康复评估与训练', '0', '康复医学', '制定并执行康复训练计划', '熟练'),
(35, '感染控制与医疗规范', '0', '医疗规范', '遵循院感管理与医疗质量规范', '熟练')
ON DUPLICATE KEY UPDATE
skill_name = VALUES(skill_name),
skill_type = VALUES(skill_type),
category = VALUES(category),
description = VALUES(description),
proficiency = VALUES(proficiency);

-- 3) 覆盖写入职业-技能关系（先删后增，避免重复）
DELETE FROM career_skills WHERE career_id BETWEEN 31 AND 36;

INSERT INTO career_skills (career_id, skill_id, importance, required_proficiency) VALUES
-- 31 临床医生
(31, 26, 3, '熟练'), (31, 27, 3, '熟练'), (31, 31, 2, '熟练'), (31, 32, 2, '掌握'), (31, 33, 3, '掌握'), (31, 35, 3, '熟练'),
-- 32 口腔医生
(32, 26, 3, '熟练'), (32, 27, 3, '熟练'), (32, 31, 2, '熟练'), (32, 32, 2, '掌握'), (32, 35, 3, '熟练'),
-- 33 药剂师
(33, 26, 2, '掌握'), (33, 30, 3, '熟练'), (33, 31, 2, '熟练'), (33, 32, 2, '掌握'), (33, 35, 3, '熟练'),
-- 34 医学检验技师
(34, 26, 2, '掌握'), (34, 29, 3, '熟练'), (34, 32, 2, '掌握'), (34, 35, 3, '熟练'),
-- 35 医学影像诊断医师
(35, 26, 3, '熟练'), (35, 28, 3, '掌握'), (35, 27, 3, '熟练'), (35, 32, 2, '掌握'), (35, 35, 3, '熟练'),
-- 36 康复治疗师
(36, 26, 2, '掌握'), (36, 34, 3, '熟练'), (36, 31, 2, '熟练'), (36, 32, 2, '掌握'), (36, 35, 3, '熟练');

SELECT 'medical careers inserted' AS status, COUNT(*) AS career_count FROM careers WHERE id BETWEEN 31 AND 36;
SELECT 'medical skills inserted' AS status, COUNT(*) AS skill_count FROM skills WHERE id BETWEEN 26 AND 35;
SELECT 'medical career_skills inserted' AS status, COUNT(*) AS rel_count FROM career_skills WHERE career_id BETWEEN 31 AND 36;
