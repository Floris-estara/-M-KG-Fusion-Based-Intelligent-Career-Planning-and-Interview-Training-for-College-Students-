-- ========================================
-- 复评功能数据库表
-- ========================================

-- 1. 复评会话表
CREATE TABLE IF NOT EXISTS review_sessions (
    id VARCHAR(50) PRIMARY KEY COMMENT '会话ID',
    user_id VARCHAR(50) NOT NULL COMMENT '用户ID',
    session_code VARCHAR(20) NOT NULL UNIQUE COMMENT '会话编号',
    title VARCHAR(100) DEFAULT '月度复评' COMMENT '会话标题',
    status VARCHAR(20) DEFAULT 'active' COMMENT '状态: active/completed/cancelled',
    total_questions INT DEFAULT 5 COMMENT '总问题数',
    completed_questions INT DEFAULT 0 COMMENT '已完成问题数',
    ai_model VARCHAR(50) DEFAULT 'glm-4' COMMENT '使用的AI模型',
    analysis_result TEXT COMMENT 'AI分析结果',
    start_time DATETIME COMMENT '开始时间',
    end_time DATETIME COMMENT '结束时间',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_user_id (user_id),
    INDEX idx_status (status),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='复评会话表';

-- 2. 复评问题表
CREATE TABLE IF NOT EXISTS review_questions (
    id VARCHAR(50) PRIMARY KEY COMMENT '问题ID',
    session_id VARCHAR(50) NOT NULL COMMENT '会话ID',
    question_number INT NOT NULL COMMENT '问题序号',
    question_text TEXT NOT NULL COMMENT '问题内容',
    dimension VARCHAR(50) COMMENT '评估维度',
    ai_generated BOOLEAN DEFAULT TRUE COMMENT '是否AI生成',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    FOREIGN KEY (session_id) REFERENCES review_sessions(id) ON DELETE CASCADE,
    INDEX idx_session_id (session_id),
    INDEX idx_question_number (session_id, question_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='复评问题表';

-- 3. 问题选项表
CREATE TABLE IF NOT EXISTS question_options (
    id VARCHAR(50) PRIMARY KEY COMMENT '选项ID',
    question_id VARCHAR(50) NOT NULL COMMENT '问题ID',
    option_key VARCHAR(10) NOT NULL COMMENT '选项键值 (A/B/C/D)',
    option_text VARCHAR(500) NOT NULL COMMENT '选项内容',
    score_value DECIMAL(5,2) COMMENT '分值',
    sort_order INT DEFAULT 0 COMMENT '排序',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    FOREIGN KEY (question_id) REFERENCES review_questions(id) ON DELETE CASCADE,
    INDEX idx_question_id (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='问题选项表';

-- 4. 用户答案表
CREATE TABLE IF NOT EXISTS user_answers (
    id VARCHAR(50) PRIMARY KEY COMMENT '答案ID',
    session_id VARCHAR(50) NOT NULL COMMENT '会话ID',
    question_id VARCHAR(50) NOT NULL COMMENT '问题ID',
    user_id VARCHAR(50) NOT NULL COMMENT '用户ID',
    selected_option VARCHAR(10) COMMENT '选择的选项',
    custom_answer TEXT COMMENT '自定义答案',
    answer_time DATETIME COMMENT '回答时间',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    FOREIGN KEY (session_id) REFERENCES review_sessions(id) ON DELETE CASCADE,
    FOREIGN KEY (question_id) REFERENCES review_questions(id) ON DELETE CASCADE,
    INDEX idx_session_id (session_id),
    INDEX idx_question_id (question_id),
    INDEX idx_user_id (user_id),
    UNIQUE KEY uk_session_question (session_id, question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户答案表';
