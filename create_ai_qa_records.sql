-- 创建ai_qa_records表（如果不存在）
-- 注意：此表用于存储AI测评的问答记录

CREATE TABLE IF NOT EXISTS ai_qa_records (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    assessment_id BIGINT NOT NULL COMMENT '关联测评ID（外键）',
    question_sequence INT NOT NULL COMMENT '问题序号',
    ai_question TEXT NOT NULL COMMENT 'AI生成的问题',
    user_answer TEXT COMMENT '用户回答（可为空）',
    question_dimension VARCHAR(50) COMMENT '问题维度（如：职业兴趣、技能评估等）',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    -- 外键约束（如果user_assessment表存在）
    -- FOREIGN KEY (assessment_id) REFERENCES user_assessment(assessment_id),

    -- 索引
    INDEX idx_assessment_id (assessment_id),
    INDEX idx_assessment_sequence (assessment_id, question_sequence),
    INDEX idx_created_at (created_at),
    INDEX idx_dimension (question_dimension)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI测评问答记录表';

-- 如果表已存在，检查并添加缺失的列
ALTER TABLE ai_qa_records
ADD COLUMN IF NOT EXISTS question_dimension VARCHAR(50) COMMENT '问题维度',
ADD COLUMN IF NOT EXISTS updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间';

-- 添加外键约束（谨慎使用，确保数据完整）
-- ALTER TABLE ai_qa_records
-- ADD CONSTRAINT fk_ai_qa_assessment_id
-- FOREIGN KEY (assessment_id) REFERENCES user_assessment(assessment_id);

-- 创建视图，方便查询
CREATE OR REPLACE VIEW v_ai_qa_summary AS
SELECT
    assessment_id,
    COUNT(*) as total_questions,
    COUNT(CASE WHEN user_answer IS NOT NULL THEN 1 END) as answered_questions,
    MIN(question_sequence) as first_question,
    MAX(question_sequence) as last_question,
    MIN(created_at) as session_start,
    MAX(updated_at) as last_update,
    GROUP_CONCAT(DISTINCT question_dimension) as dimensions_covered
FROM ai_qa_records
GROUP BY assessment_id;

-- 示例查询
-- 1. 查询某个测评的所有问答记录
-- SELECT * FROM ai_qa_records WHERE assessment_id = [测评ID] ORDER BY question_sequence;

-- 2. 查询未回答的问题
-- SELECT * FROM ai_qa_records WHERE assessment_id = [测评ID] AND user_answer IS NULL;

-- 3. 统计各维度的问题数量
-- SELECT question_dimension, COUNT(*) FROM ai_qa_records
-- WHERE assessment_id = [测评ID]
-- GROUP BY question_dimension;

SELECT 'ai_qa_records表创建或更新完成！' as result;