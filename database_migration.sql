-- ============================================================
-- 动态AI测评系统 数据库迁移脚本
-- 基于COMET职业能力理论
-- ============================================================

-- 1. ai_qa_records 表新增字段
ALTER TABLE ai_qa_records
    ADD COLUMN IF NOT EXISTS difficulty_level     INT          DEFAULT 1    COMMENT '难度等级 1=KF功能性 2=KP过程性 3=KC整体化设计',
    ADD COLUMN IF NOT EXISTS dimension_scores     TEXT                      COMMENT 'AI对本题8维评分JSON {"直观性展示":80,...}',
    ADD COLUMN IF NOT EXISTS answer_time_seconds  INT          DEFAULT 0    COMMENT '用户答题耗时（秒）',
    ADD COLUMN IF NOT EXISTS ai_evaluation        VARCHAR(500)              COMMENT 'AI对本题答案的简短评价（30字内）';

-- 2. ai_assessment_detail 表新增字段
ALTER TABLE ai_assessment_detail
    ADD COLUMN IF NOT EXISTS session_state  MEDIUMTEXT   COMMENT '动态测评会话状态JSON（含8维累计得分、已覆盖维度、弱项、当前难度等）';

-- ============================================================
-- session_state 字段存储结构说明：
-- {
--   "dimension_scores": {
--     "直观性展示": [80, 75, 85],   -- 每次得分数组
--     "功能性": [70, 80],
--     "使用价值导向": [60],
--     "经济性": [],
--     "工作过程导向": [75, 70],
--     "社会接受度": [],
--     "环保性": [],
--     "创造性": [65]
--   },
--   "covered_dimensions": ["直观性展示","功能性","工作过程导向"],
--   "weak_dimensions": ["社会接受度","环保性"],
--   "current_difficulty": 2,
--   "question_count": 5,
--   "comet_level": "过程性能力",
--   "should_end": false
-- }
-- ============================================================

-- 验证迁移结果
SELECT 'ai_qa_records 新字段' AS table_name,
       COLUMN_NAME, DATA_TYPE, COLUMN_COMMENT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = 'coursedesign202312010708'
  AND TABLE_NAME = 'ai_qa_records'
  AND COLUMN_NAME IN ('difficulty_level','dimension_scores','answer_time_seconds','ai_evaluation');

SELECT 'ai_assessment_detail 新字段' AS table_name,
       COLUMN_NAME, DATA_TYPE, COLUMN_COMMENT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = 'coursedesign202312010708'
  AND TABLE_NAME = 'ai_assessment_detail'
  AND COLUMN_NAME = 'session_state';
