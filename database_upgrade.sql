-- AI测评系统数据库升级脚本
-- 智能化测评中心 (AI Assessment Hub) 多模态增强

-- 1. 创建增强的测评问题表
CREATE TABLE IF NOT EXISTS assessment_questions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    assessment_id BIGINT NOT NULL,
    question_sequence INT NOT NULL,
    question_type VARCHAR(50) NOT NULL COMMENT 'TEXT_DIALOGUE, CHOICE, SCALE, RATING',
    dimension VARCHAR(50) NOT NULL COMMENT 'PERSONALITY, SKILL, INTEREST, VALUES',
    question_text TEXT NOT NULL,
    question_options JSON COMMENT '选择题选项',
    user_answer TEXT,
    ai_analysis TEXT COMMENT 'AI对答案的分析',
    weight DECIMAL(3,2) DEFAULT 1.0 COMMENT '问题权重',
    required BOOLEAN DEFAULT TRUE COMMENT '是否必答',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    answered_at DATETIME,
    generation_rule TEXT COMMENT '生成规则',
    parent_question_id BIGINT COMMENT '父问题ID(用于追问)',
    FOREIGN KEY (assessment_id) REFERENCES user_assessment(id),
    FOREIGN KEY (parent_question_id) REFERENCES assessment_questions(id),
    INDEX idx_assessment_id (assessment_id),
    INDEX idx_dimension (dimension),
    INDEX idx_sequence (assessment_id, question_sequence)
);

-- 2. 更新用户测评表，增加测评模式字段
ALTER TABLE user_assessment
ADD COLUMN assessment_mode VARCHAR(50) DEFAULT 'MIXED' COMMENT 'MIXED, TEXT_ONLY, CHOICE_ONLY',
ADD COLUMN ai_model VARCHAR(100) DEFAULT 'glm-4',
ADD COLUMN token_usage INT DEFAULT 0,
ADD COLUMN cognitive_style JSON COMMENT '认知风格分析结果',
ADD COLUMN interaction_preferences JSON COMMENT '交互偏好';

-- 3. 创建用户画像表
CREATE TABLE IF NOT EXISTS user_profile (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    assessment_id BIGINT NOT NULL,
    profile_type VARCHAR(50) NOT NULL COMMENT 'PERSONALITY, SKILL, INTEREST, VALUES, COMPREHENSIVE',
    profile_data JSON NOT NULL COMMENT '画像数据',
    confidence_score DECIMAL(3,2) COMMENT '置信度',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES user(id),
    FOREIGN KEY (assessment_id) REFERENCES user_assessment(id),
    UNIQUE KEY uk_user_assessment_type (user_id, assessment_id, profile_type),
    INDEX idx_user_id (user_id),
    INDEX idx_assessment_id (assessment_id)
);

-- 4. 创建学习资源表
CREATE TABLE IF NOT EXISTS learning_resources (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    resource_type VARCHAR(50) NOT NULL COMMENT 'COURSE, BOOK, PROJECT, MENTORSHIP, ONLINE',
    provider VARCHAR(255),
    difficulty VARCHAR(50) COMMENT 'BEGINNER, INTERMEDIATE, ADVANCED',
    duration VARCHAR(100),
    cost_type VARCHAR(50) COMMENT 'FREE, PAID, SUBSCRIPTION',
    cost_amount DECIMAL(10,2),
    format VARCHAR(50) COMMENT 'ONLINE, OFFLINE, MIXED',
    rating DECIMAL(3,2),
    url VARCHAR(500),
    tags JSON,
    is_active BOOLEAN DEFAULT TRUE,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_type (resource_type),
    INDEX idx_difficulty (difficulty),
    INDEX idx_cost_type (cost_type)
);

-- 5. 创建学习资源推荐记录表
CREATE TABLE IF NOT EXISTS resource_recommendations (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    assessment_id BIGINT NOT NULL,
    resource_id BIGINT NOT NULL,
    recommendation_score DECIMAL(3,2) COMMENT '推荐分数',
    recommendation_reason TEXT,
    user_feedback VARCHAR(20) COMMENT 'HELPFUL, NOT_HELPFUL, NOT_STARTED',
    status VARCHAR(20) DEFAULT 'RECOMMENDED' COMMENT 'RECOMMENDED, STARTED, COMPLETED',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES user(id),
    FOREIGN KEY (assessment_id) REFERENCES user_assessment(id),
    FOREIGN KEY (resource_id) REFERENCES learning_resources(id),
    INDEX idx_user_id (user_id),
    INDEX idx_assessment_id (assessment_id)
);

-- 6. 创建增强的测评报告表
CREATE TABLE IF NOT EXISTS enhanced_assessment_reports (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    assessment_id BIGINT NOT NULL,
    user_id INT NOT NULL,
    report_title VARCHAR(255) NOT NULL,
    natural_interpretation TEXT COMMENT '自然语言解读',
    personality_analysis JSON,
    skill_analysis JSON,
    interest_analysis JSON,
    values_analysis JSON,
    career_recommendations JSON,
    development_suggestions JSON,
    learning_resources JSON,
    overall_summary TEXT,
    report_version VARCHAR(20) DEFAULT '2.0',
    is_public BOOLEAN DEFAULT FALSE,
    view_count INT DEFAULT 0,
    download_count INT DEFAULT 0,
    share_count INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (assessment_id) REFERENCES user_assessment(id),
    FOREIGN KEY (user_id) REFERENCES user(id),
    INDEX idx_assessment_id (assessment_id),
    INDEX idx_user_id (user_id),
    INDEX idx_created_at (created_at)
);

-- 7. 创建AI对话会话表
CREATE TABLE IF NOT EXISTS ai_conversation_sessions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    assessment_id BIGINT NOT NULL,
    session_id VARCHAR(100) NOT NULL UNIQUE,
    ai_model VARCHAR(100) DEFAULT 'glm-4',
    system_prompt TEXT,
    conversation_context JSON,
    total_tokens INT DEFAULT 0,
    session_status VARCHAR(50) DEFAULT 'ACTIVE' COMMENT 'ACTIVE, PAUSED, COMPLETED',
    last_activity_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (assessment_id) REFERENCES user_assessment(id),
    INDEX idx_assessment_id (assessment_id),
    INDEX idx_session_id (session_id)
);

-- 8. 插入默认的学习资源数据
INSERT INTO learning_resources (title, description, resource_type, provider, difficulty, cost_type) VALUES
('Python编程入门', '零基础学习Python编程语言', 'COURSE', '在线教育平台', 'BEGINNER', 'FREE'),
('数据结构与算法', '掌握常用数据结构和算法', 'COURSE', '技术学习网站', 'INTERMEDIATE', 'FREE'),
('项目管理实战', '学习项目管理的最佳实践', 'COURSE', '职业培训机构', 'INTERMEDIATE', 'PAID'),
('设计思维训练', '培养创新设计思维能力', 'PROJECT', '设计工作室', 'BEGINNER', 'FREE'),
('职业发展规划', '制定个人职业发展计划', 'MENTORSHIP', '职业咨询机构', 'BEGINNER', 'PAID');

-- 9. 更新AI测评详情表，增加更多字段
ALTER TABLE ai_assessment_detail
ADD COLUMN session_status VARCHAR(50) DEFAULT 'ACTIVE',
ADD COLUMN ai_response_time INT COMMENT 'AI响应时间(ms)',
ADD COLUMN user_satisfaction INT COMMENT '用户满意度(1-5)',
ADD COLUMN conversation_quality DECIMAL(3,2) COMMENT '对话质量评分';

-- 10. 创建测评模板表
CREATE TABLE IF NOT EXISTS assessment_templates (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    template_name VARCHAR(255) NOT NULL,
    template_type VARCHAR(50) NOT NULL COMMENT 'CAREER, SKILL, PERSONALITY, CUSTOM',
    target_audience VARCHAR(100),
    description TEXT,
    question_structure JSON COMMENT '问题结构配置',
    ai_prompts JSON COMMENT 'AI提示词配置',
    is_active BOOLEAN DEFAULT TRUE,
    usage_count INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_template_type (template_type),
    INDEX idx_target_audience (target_audience)
);

-- 11. 插入默认测评模板
INSERT INTO assessment_templates (template_name, template_type, target_audience, description) VALUES
('大学生职业规划测评', 'CAREER', 'COLLEGE_STUDENT', '专为大学生设计的职业规划测评'),
('职场新人技能评估', 'SKILL', 'ENTRY_LEVEL', '评估职场新人的核心技能'),
('IT技术人员专业测评', 'CAREER', 'IT_PROFESSIONAL', '针对IT技术人员的专业能力测评'),
('管理能力评估', 'SKILL', 'MANAGER', '评估管理者的综合能力');

-- 12. 创建用户反馈表
CREATE TABLE IF NOT EXISTS assessment_feedback (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    assessment_id BIGINT NOT NULL,
    user_id INT NOT NULL,
    feedback_type VARCHAR(50) NOT NULL COMMENT 'QUESTION, REPORT, EXPERIENCE',
    rating INT COMMENT '评分(1-5)',
    feedback_text TEXT,
    feedback_data JSON COMMENT '结构化反馈数据',
    is_anonymous BOOLEAN DEFAULT FALSE,
    status VARCHAR(20) DEFAULT 'PENDING' COMMENT 'PENDING, REVIEWED, RESOLVED',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (assessment_id) REFERENCES user_assessment(id),
    FOREIGN KEY (user_id) REFERENCES user(id),
    INDEX idx_assessment_id (assessment_id),
    INDEX idx_feedback_type (feedback_type),
    INDEX idx_status (status)
);

-- 13. 创建系统配置表
CREATE TABLE IF NOT EXISTS ai_system_config (
    id INT PRIMARY KEY AUTO_INCREMENT,
    config_key VARCHAR(100) NOT NULL UNIQUE,
    config_value TEXT,
    config_type VARCHAR(50) COMMENT 'STRING, JSON, NUMBER, BOOLEAN',
    description TEXT,
    is_active BOOLEAN DEFAULT TRUE,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_config_key (config_key)
);

-- 14. 插入系统配置
INSERT INTO ai_system_config (config_key, config_value, config_type, description) VALUES
('max_questions_per_assessment', '15', 'NUMBER', '每个测评的最大问题数'),
('default_temperature', '0.7', 'NUMBER', 'AI生成问题的默认温度参数'),
('enable_voice_input', 'true', 'BOOLEAN', '是否启用语音输入'),
('follow_up_probability', '0.3', 'NUMBER', '触发追问的概率'),
('report_cache_hours', '24', 'NUMBER', '报告缓存时间（小时）');

-- 15. 创建优化索引
CREATE INDEX idx_user_assessments_type_status ON user_assessment(user_id, assessment_type, assessment_status);
CREATE INDEX idx_assessment_questions_type_dim ON assessment_questions(question_type, dimension);
CREATE INDEX idx_reports_user_created ON enhanced_assessment_reports(user_id, created_at);

-- 16. 添加数据库版本记录
CREATE TABLE IF NOT EXISTS database_version (
    version VARCHAR(50) PRIMARY KEY,
    description TEXT,
    applied_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO database_version (version, description) VALUES
('2.0.0', 'AI测评中心多模态增强升级'),
('2.0.1', '增加学习资源推荐功能'),
('2.0.2', '优化AI对话管理'),
('2.0.3', '增加用户反馈系统');

-- 升级完成提示
SELECT 'AI测评系统数据库升级完成！版本: 2.0.x' AS upgrade_status;