-- ============================================================
-- AI大学生职业规划与能力测评系统 - 本地完整建库脚本
-- 数据库: coursedesign202312010708 (MySQL 8.0, utf8mb4)
-- ============================================================
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ------------------------------------------------------------
-- 1. 用户账号表
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
    user_id     INT PRIMARY KEY AUTO_INCREMENT,
    username    VARCHAR(50)  NOT NULL UNIQUE COMMENT '用户名',
    password    VARCHAR(255) NOT NULL COMMENT '密码(明文)',
    email       VARCHAR(100) COMMENT '邮箱',
    age         INT DEFAULT 0 COMMENT '年龄',
    avatar      VARCHAR(255) COMMENT '头像',
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
    role        VARCHAR(50) DEFAULT '普通用户' COMMENT '角色: 普通用户/管理员/超级管理员',
    status      INT DEFAULT 1 COMMENT '账号状态: 1正常 0禁用'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ------------------------------------------------------------
-- 2. 用户能力画像
-- ------------------------------------------------------------
DROP TABLE IF EXISTS user_portrait;
CREATE TABLE user_portrait (
    portrait_id            INT PRIMARY KEY AUTO_INCREMENT,
    user_id                INT NOT NULL,
    ability_score          INT DEFAULT 0,
    personality_trait      VARCHAR(255),
    development_suggestion VARCHAR(1000),
    comprehensive_analysis VARCHAR(1000),
    KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户能力画像';

-- ------------------------------------------------------------
-- 3. 用户履历详情
-- ------------------------------------------------------------
DROP TABLE IF EXISTS user_detail;
CREATE TABLE user_detail (
    id                   INT PRIMARY KEY AUTO_INCREMENT,
    u_id                 INT NOT NULL COMMENT '关联user.user_id',
    role_type            VARCHAR(50),
    education_background VARCHAR(255),
    internship_experience VARCHAR(500),
    professional_cert    VARCHAR(255),
    industry_preference  VARCHAR(255),
    KEY idx_u (u_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户履历详情';

-- ------------------------------------------------------------
-- 4. 测评记录
-- ------------------------------------------------------------
DROP TABLE IF EXISTS user_assessment;
CREATE TABLE user_assessment (
    assessment_id        BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id              INT NOT NULL,
    assessment_type      VARCHAR(50) COMMENT 'AI_DIALOGUE / COMET 等',
    device_type          VARCHAR(50),
    ip_address           VARCHAR(50),
    assessment_status    VARCHAR(50) COMMENT 'COMPLETED / UNFINISHED',
    start_time           DATETIME,
    end_time             DATETIME,
    create_by            VARCHAR(50) DEFAULT 'admin',
    create_time          DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time          DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    assessment_report_id BIGINT,
    KEY idx_user (user_id),
    KEY idx_type (assessment_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='测评记录';

-- ------------------------------------------------------------
-- 5. AI测评会话详情
-- ------------------------------------------------------------
DROP TABLE IF EXISTS ai_assessment_detail;
CREATE TABLE ai_assessment_detail (
    id               BIGINT PRIMARY KEY AUTO_INCREMENT,
    assessment_id    BIGINT,
    session_id       VARCHAR(100),
    dialogue_history MEDIUMTEXT COMMENT '对话历史JSON',
    ai_model         VARCHAR(100),
    token_usage      INT DEFAULT 0,
    session_state    MEDIUMTEXT COMMENT '动态测评会话状态JSON',
    created_at       DATETIME DEFAULT CURRENT_TIMESTAMP,
    KEY idx_assessment (assessment_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI测评会话详情';

-- ------------------------------------------------------------
-- 6. AI问答记录
-- ------------------------------------------------------------
DROP TABLE IF EXISTS ai_qa_records;
CREATE TABLE ai_qa_records (
    id                 BIGINT PRIMARY KEY AUTO_INCREMENT,
    assessment_id      BIGINT NOT NULL,
    question_sequence  INT NOT NULL,
    ai_question        TEXT,
    user_answer        TEXT,
    question_dimension VARCHAR(50),
    difficulty_level   INT DEFAULT 1 COMMENT '1=KF 2=KP 3=KC',
    dimension_scores   TEXT COMMENT '8维评分JSON',
    answer_time_seconds INT DEFAULT 0,
    ai_evaluation      VARCHAR(500),
    created_at         DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at         DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_assessment (assessment_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI问答记录';

-- ------------------------------------------------------------
-- 7. 测评报告
-- ------------------------------------------------------------
DROP TABLE IF EXISTS user_assessment_report;
CREATE TABLE user_assessment_report (
    report_id             BIGINT PRIMARY KEY AUTO_INCREMENT,
    assessment_id         BIGINT,
    user_id               INT,
    report_title          VARCHAR(255),
    personality_score     VARCHAR(1000) COMMENT '性格得分JSON',
    interest_score        VARCHAR(1000) COMMENT '兴趣得分JSON',
    skill_score           VARCHAR(1000) COMMENT '技能得分JSON',
    values_summary        TEXT,
    career_recommendation TEXT,
    ai_interpretation     TEXT,
    report_generate_time  DATETIME,
    download_count        INT DEFAULT 0,
    user_feedback         TINYINT,
    create_time           DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time           DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_assessment (assessment_id),
    KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='测评报告';

-- ------------------------------------------------------------
-- 8. 职业表
-- ------------------------------------------------------------
DROP TABLE IF EXISTS careers;
CREATE TABLE careers (
    id           INT PRIMARY KEY AUTO_INCREMENT,
    career_name  VARCHAR(100) NOT NULL,
    industry     VARCHAR(100),
    description  TEXT,
    salary_range VARCHAR(50),
    demand_trend VARCHAR(50),
    created_at   DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='职业表';

-- ------------------------------------------------------------
-- 9. 技能表
-- ------------------------------------------------------------
DROP TABLE IF EXISTS skills;
CREATE TABLE skills (
    id          INT PRIMARY KEY AUTO_INCREMENT,
    skill_name  VARCHAR(100) NOT NULL,
    skill_type  VARCHAR(20) COMMENT '0硬技能 1软技能',
    category    VARCHAR(100),
    description TEXT,
    proficiency VARCHAR(20),
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='技能表';

-- ------------------------------------------------------------
-- 10. 职业-技能关联
-- ------------------------------------------------------------
DROP TABLE IF EXISTS career_skills;
CREATE TABLE career_skills (
    id                   INT PRIMARY KEY AUTO_INCREMENT,
    career_id            INT,
    skill_id             INT,
    importance           INT DEFAULT 1 COMMENT '3高 2中 1低',
    required_proficiency VARCHAR(20),
    KEY idx_career (career_id),
    KEY idx_skill (skill_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='职业-技能关联';

-- ------------------------------------------------------------
-- 11. 学习资源
-- ------------------------------------------------------------
DROP TABLE IF EXISTS resource;
CREATE TABLE resource (
    id             INT PRIMARY KEY AUTO_INCREMENT,
    resource_name  VARCHAR(255) NOT NULL,
    resource_type  VARCHAR(50),
    description    TEXT,
    cover_url      VARCHAR(255),
    resource_url   VARCHAR(500),
    upload_user_id INT,
    status         INT DEFAULT 1 COMMENT '0待审核 1通过 2驳回 3下架',
    validity_start VARCHAR(50),
    validity_end   VARCHAR(50),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学习资源';

-- ------------------------------------------------------------
-- 12. 资源-技能关联
-- ------------------------------------------------------------
DROP TABLE IF EXISTS resource_skill_rel;
CREATE TABLE resource_skill_rel (
    id          INT PRIMARY KEY AUTO_INCREMENT,
    resource_id INT,
    skill_id    INT,
    KEY idx_resource (resource_id),
    KEY idx_skill (skill_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资源-技能关联';

-- ------------------------------------------------------------
-- 13. 资源-职业关联
-- ------------------------------------------------------------
DROP TABLE IF EXISTS resource_career_rel;
CREATE TABLE resource_career_rel (
    id          INT PRIMARY KEY AUTO_INCREMENT,
    resource_id INT,
    career_id   INT,
    KEY idx_resource (resource_id),
    KEY idx_career (career_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资源-职业关联';

-- ------------------------------------------------------------
-- 14. 用户职业匹配(人工推荐)
-- ------------------------------------------------------------
DROP TABLE IF EXISTS user_career_match;
CREATE TABLE user_career_match (
    match_id           INT PRIMARY KEY AUTO_INCREMENT,
    career_id          INT,
    user_id            INT,
    match_score        INT,
    match_dimension    VARCHAR(50),
    match_basis        VARCHAR(100),
    recommend_reason   TEXT,
    recommend_priority INT,
    is_favorite        INT DEFAULT 0,
    create_time        DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time        DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户职业匹配';

-- ------------------------------------------------------------
-- 15. 职业匹配结果(AI测评写入)
-- ------------------------------------------------------------
DROP TABLE IF EXISTS career_match_result;
CREATE TABLE career_match_result (
    match_id    INT PRIMARY KEY AUTO_INCREMENT,
    user_id     INT,
    top1_job    VARCHAR(100),
    match_score DECIMAL(10,2),
    top2_job    VARCHAR(100),
    top2_score  DECIMAL(10,2),
    match_time  DATETIME DEFAULT CURRENT_TIMESTAMP,
    is_favorite INT DEFAULT 0,
    KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='职业匹配结果';

-- ------------------------------------------------------------
-- 16. 职业差距分析
-- ------------------------------------------------------------
DROP TABLE IF EXISTS career_gap_analysis;
CREATE TABLE career_gap_analysis (
    gap_id               INT PRIMARY KEY AUTO_INCREMENT,
    match_id             INT,
    skill_gap            TEXT,
    required_course      TEXT,
    required_certificate TEXT,
    soft_skill_gap       TEXT,
    file_url             VARCHAR(255),
    analysis_time        DATETIME DEFAULT CURRENT_TIMESTAMP,
    KEY idx_match (match_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='职业差距分析';

-- ------------------------------------------------------------
-- 17. 技能差距分析
-- ------------------------------------------------------------
DROP TABLE IF EXISTS skill_gap_analysis;
CREATE TABLE skill_gap_analysis (
    gap_id               INT PRIMARY KEY AUTO_INCREMENT,
    match_id             INT,
    gap_level            INT DEFAULT 1,
    hard_skill_gap       TEXT,
    required_course      TEXT,
    soft_skill_gap       TEXT,
    required_certificate TEXT,
    gap_report_url       VARCHAR(255),
    analysis_time        VARCHAR(50),
    update_time          VARCHAR(50),
    KEY idx_match (match_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='技能差距分析';

-- ------------------------------------------------------------
-- 18. 学习计划
-- ------------------------------------------------------------
DROP TABLE IF EXISTS learning_plan;
CREATE TABLE learning_plan (
    id         INT PRIMARY KEY AUTO_INCREMENT,
    user_id    INT,
    career_id  INT,
    plan_name  VARCHAR(100),
    progress   INT DEFAULT 0,
    status     INT DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    start_time DATETIME,
    end_time   DATETIME,
    KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学习计划';

-- ------------------------------------------------------------
-- 19. 学习计划任务明细
-- ------------------------------------------------------------
DROP TABLE IF EXISTS learning_plan_detail;
CREATE TABLE learning_plan_detail (
    id                    INT PRIMARY KEY AUTO_INCREMENT,
    plan_id               INT,
    module_name           VARCHAR(100),
    task_name             VARCHAR(255),
    task_type             INT DEFAULT 1,
    skill_id              INT,
    resource_id           INT,
    estimated_hours       VARCHAR(20),
    scheduled_month       INT,
    scheduled_week        INT,
    score                 INT DEFAULT 0,
    status                INT DEFAULT 0,
    progress_contribution INT DEFAULT 0,
    notes                 TEXT,
    created_at            DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at            DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    actual_complete_time  VARCHAR(50),
    last_learn_time       VARCHAR(50),
    learn_duration        VARCHAR(50),
    KEY idx_plan (plan_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学习计划任务明细';

-- ------------------------------------------------------------
-- 20. 学习行为轨迹
-- ------------------------------------------------------------
DROP TABLE IF EXISTS learning_trace;
CREATE TABLE learning_trace (
    id               INT PRIMARY KEY AUTO_INCREMENT,
    user_id          INT NOT NULL,
    plan_id          INT,
    decision_log_id  INT,
    decision_version VARCHAR(64) DEFAULT '',
    task_title       VARCHAR(255) DEFAULT '',
    event_type       VARCHAR(64) NOT NULL,
    progress         INT DEFAULT 0,
    status           INT DEFAULT 0,
    resource_url     VARCHAR(512) DEFAULT '',
    meta_json        TEXT,
    created_at       DATETIME DEFAULT CURRENT_TIMESTAMP,
    KEY idx_user (user_id),
    KEY idx_plan (plan_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学习行为轨迹';

-- ------------------------------------------------------------
-- 21. 复评会话
-- ------------------------------------------------------------
DROP TABLE IF EXISTS review_sessions;
CREATE TABLE review_sessions (
    id                  VARCHAR(50) PRIMARY KEY,
    user_id             VARCHAR(50) NOT NULL,
    session_code        VARCHAR(20) NOT NULL UNIQUE,
    title               VARCHAR(100) DEFAULT '月度复评',
    status              VARCHAR(20) DEFAULT 'active',
    total_questions     INT DEFAULT 5,
    completed_questions INT DEFAULT 0,
    ai_model            VARCHAR(50) DEFAULT 'glm-4',
    analysis_result     TEXT,
    start_time          DATETIME,
    end_time            DATETIME,
    created_at          DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='复评会话';

-- ------------------------------------------------------------
-- 22. 复评问题
-- ------------------------------------------------------------
DROP TABLE IF EXISTS review_questions;
CREATE TABLE review_questions (
    id              VARCHAR(50) PRIMARY KEY,
    session_id      VARCHAR(50) NOT NULL,
    question_number INT NOT NULL,
    question_text   TEXT NOT NULL,
    dimension       VARCHAR(50),
    ai_generated    TINYINT DEFAULT 1,
    created_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
    KEY idx_session (session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='复评问题';

-- ------------------------------------------------------------
-- 23. 问题选项
-- ------------------------------------------------------------
DROP TABLE IF EXISTS question_options;
CREATE TABLE question_options (
    id          VARCHAR(50) PRIMARY KEY,
    question_id VARCHAR(50) NOT NULL,
    option_key  VARCHAR(10),
    option_text VARCHAR(500),
    score_value DECIMAL(5,2),
    sort_order  INT DEFAULT 0,
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
    KEY idx_question (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='问题选项';

-- ------------------------------------------------------------
-- 24. 用户作答记录
-- ------------------------------------------------------------
DROP TABLE IF EXISTS user_answers;
CREATE TABLE user_answers (
    id              VARCHAR(50) PRIMARY KEY,
    session_id      VARCHAR(50) NOT NULL,
    question_id     VARCHAR(50) NOT NULL,
    user_id         VARCHAR(50) NOT NULL,
    selected_option VARCHAR(10),
    custom_answer   TEXT,
    answer_time     DATETIME,
    created_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_session (session_id),
    KEY idx_question (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户作答记录';

-- ------------------------------------------------------------
-- 25. 面试题目
-- ------------------------------------------------------------
DROP TABLE IF EXISTS interview_question;
CREATE TABLE interview_question (
    id                   INT PRIMARY KEY AUTO_INCREMENT,
    interview_id         INT,
    question_type        VARCHAR(50),
    category             VARCHAR(50),
    difficulty           VARCHAR(20),
    question             TEXT,
    question_context     TEXT,
    correct_answer       TEXT,
    time_limit           INT,
    sort_order           INT,
    answer               TEXT,
    answer_type          VARCHAR(20),
    answer_time          DATETIME,
    answer_duration      INT,
    attempt_count        INT DEFAULT 0,
    score                INT,
    max_score            INT,
    accuracy             DOUBLE,
    comment              TEXT,
    evaluation_criteria  TEXT,
    ai_analysis          TEXT,
    ai_suggestion        TEXT,
    ai_keywords          TEXT,
    ai_confidence        DOUBLE,
    interviewer_feedback TEXT,
    interviewer_score    INT,
    interviewer_notes    TEXT,
    create_time          DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time          DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    is_required          TINYINT DEFAULT 1,
    question_source      VARCHAR(50),
    tags                 VARCHAR(255),
    KEY idx_interview (interview_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='面试题目';

-- ------------------------------------------------------------
-- 26. 模拟面试
-- ------------------------------------------------------------
DROP TABLE IF EXISTS simulation_interview;
CREATE TABLE simulation_interview (
    id                     INT PRIMARY KEY AUTO_INCREMENT,
    user_id                INT,
    interview_type         VARCHAR(50),
    difficulty             VARCHAR(20),
    duration               INT,
    target_position        VARCHAR(100),
    target_company         VARCHAR(100),
    industry               VARCHAR(100),
    interview_date         DATETIME,
    start_time             DATETIME,
    end_time               DATETIME,
    interviewer            VARCHAR(100),
    status                 VARCHAR(20) DEFAULT '未开始',
    current_question_index INT DEFAULT 0,
    total_questions        INT DEFAULT 0,
    total_score            INT,
    average_score          DOUBLE,
    technical_score        INT,
    communication_score    INT,
    logic_score            INT,
    expression_score       INT,
    attitude_score         INT,
    overall_feedback       TEXT,
    strengths              TEXT,
    weaknesses             TEXT,
    suggestions            TEXT,
    ai_analysis            TEXT,
    create_time            DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time            DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by             VARCHAR(50),
    is_public              TINYINT DEFAULT 0,
    view_count             INT DEFAULT 0,
    question_bank          VARCHAR(100),
    enable_recording       TINYINT DEFAULT 0,
    enable_video           TINYINT DEFAULT 0,
    language               VARCHAR(20),
    time_limit             INT,
    pause_count            INT DEFAULT 0,
    hint_count             INT DEFAULT 0,
    total_duration         BIGINT,
    KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='模拟面试';

-- ------------------------------------------------------------
-- 27. 面试报告
-- ------------------------------------------------------------
DROP TABLE IF EXISTS interview_report;
CREATE TABLE interview_report (
    id                    INT PRIMARY KEY AUTO_INCREMENT,
    interview_id          INT,
    total_score           INT,
    average_score         DOUBLE,
    max_score             INT,
    grade_level           VARCHAR(20),
    performance_level     VARCHAR(20),
    technical_score       INT,
    communication_score   INT,
    logical_score         INT,
    professional_score    INT,
    attitude_score        INT,
    potential_score       INT,
    strength_analysis     TEXT,
    weakness_analysis     TEXT,
    skill_gaps            TEXT,
    improvement_plan      TEXT,
    career_recommendation TEXT,
    conclusion            TEXT,
    suggestion            TEXT,
    ai_detailed_analysis  TEXT,
    personality_analysis  TEXT,
    stress_response       TEXT,
    problem_solving       TEXT,
    competitive_advantages TEXT,
    areas_for_improvement TEXT,
    market_fit            TEXT,
    salary_expectation    TEXT,
    career_path           TEXT,
    total_questions       INT,
    answered_questions    INT,
    correct_answers       INT,
    answer_accuracy       DOUBLE,
    average_response_time INT,
    total_duration        BIGINT,
    report_time           DATETIME,
    update_time           DATETIME,
    generated_by          VARCHAR(50),
    report_version        VARCHAR(20),
    confidence_score      DOUBLE,
    industry_benchmark    TEXT,
    peer_comparison       TEXT,
    historical_trend      TEXT,
    improvement_rate      VARCHAR(20),
    recommended_courses   TEXT,
    recommended_skills    TEXT,
    reading_list          TEXT,
    practice_projects     TEXT,
    status                VARCHAR(20),
    is_shared             TINYINT DEFAULT 0,
    view_count            INT DEFAULT 0,
    download_count        INT DEFAULT 0,
    KEY idx_interview (interview_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='面试报告';

-- ------------------------------------------------------------
-- 28. 统一引擎特征快照
-- ------------------------------------------------------------
DROP TABLE IF EXISTS unified_feature_snapshot;
CREATE TABLE unified_feature_snapshot (
    id                INT PRIMARY KEY AUTO_INCREMENT,
    user_id           INT NOT NULL,
    career_name       VARCHAR(255) NOT NULL,
    dim_scores_json   TEXT,
    assessment_text   TEXT,
    ability_tags_json TEXT,
    trace_count       INT DEFAULT 0,
    model_provider    VARCHAR(64) DEFAULT '',
    model_name        VARCHAR(128) DEFAULT '',
    created_at        DATETIME DEFAULT CURRENT_TIMESTAMP,
    KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='统一引擎特征快照';

-- ------------------------------------------------------------
-- 29. 统一引擎决策日志
-- ------------------------------------------------------------
DROP TABLE IF EXISTS unified_decision_log;
CREATE TABLE unified_decision_log (
    id                 INT PRIMARY KEY AUTO_INCREMENT,
    user_id            INT NOT NULL,
    feature_snapshot_id INT NOT NULL,
    decision_version   VARCHAR(64) DEFAULT '',
    career_type        VARCHAR(64) DEFAULT '',
    ahp_match_score    DECIMAL(10,2) DEFAULT 0,
    recommended_top_skill VARCHAR(255) DEFAULT '',
    base_reward        DECIMAL(10,2) DEFAULT 0,
    enhanced_reward    DECIMAL(10,2) DEFAULT 0,
    policy_arm         VARCHAR(64) DEFAULT '',
    policy_reward      DECIMAL(10,3) DEFAULT 0,
    observed_reward    DECIMAL(10,3) DEFAULT 0,
    feedback_applied   TINYINT DEFAULT 0,
    decision_json      LONGTEXT,
    created_at         DATETIME DEFAULT CURRENT_TIMESTAMP,
    KEY idx_user (user_id),
    KEY idx_snapshot (feature_snapshot_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='统一引擎决策日志';

-- ------------------------------------------------------------
-- 30. 统一引擎策略臂统计
-- ------------------------------------------------------------
DROP TABLE IF EXISTS unified_policy_stat;
CREATE TABLE unified_policy_stat (
    id         INT PRIMARY KEY AUTO_INCREMENT,
    policy_arm VARCHAR(64) NOT NULL UNIQUE,
    pull_count INT NOT NULL DEFAULT 0,
    avg_reward DECIMAL(10,3) NOT NULL DEFAULT 0,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='策略臂统计';

-- ------------------------------------------------------------
-- 31. 用户职业数据汇总快照
-- ------------------------------------------------------------
DROP TABLE IF EXISTS user_career_snapshot;
CREATE TABLE user_career_snapshot (
    user_id        INT NOT NULL PRIMARY KEY,
    snapshot_json  JSON NOT NULL,
    schema_version VARCHAR(16) NOT NULL DEFAULT 'v1',
    created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_updated (updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户职业数据汇总快照';

-- ------------------------------------------------------------
-- 32. 用户职业事件时间线
-- ------------------------------------------------------------
DROP TABLE IF EXISTS user_career_event;
CREATE TABLE user_career_event (
    id           BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id      INT NOT NULL,
    event_type   VARCHAR(64) NOT NULL,
    ref_type     VARCHAR(32),
    ref_id       VARCHAR(64),
    payload_json JSON,
    created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_user_created (user_id, created_at),
    KEY idx_event_type (event_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户职业事件时间线';

-- ------------------------------------------------------------
-- 33. 用户图谱画像(Node服务写入)
-- ------------------------------------------------------------
DROP TABLE IF EXISTS user_graph_portrait;
CREATE TABLE user_graph_portrait (
    id                        BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id                   INT NOT NULL,
    quick_career_type         VARCHAR(64),
    target_career             VARCHAR(128) NOT NULL,
    target_city               VARCHAR(64) NOT NULL,
    major                     VARCHAR(128) NOT NULL,
    education                 VARCHAR(32) NOT NULL,
    weekly_hours              INT NOT NULL DEFAULT 10,
    skill_gap_score           INT DEFAULT 0,
    skill_gap_level           VARCHAR(32),
    target_career_skills_json JSON,
    city_hot_skills_json      JSON,
    major_adaptation_path_json JSON,
    risk_items_json           JSON,
    action_plan_3m_json       JSON,
    report_json               JSON,
    status                    TINYINT NOT NULL DEFAULT 1,
    created_at                DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_profile (user_id),
    KEY idx_target_career (target_career)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户图谱画像';

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================
-- 种子数据
-- ============================================================

-- 用户账号（密码为明文）
INSERT INTO `user` (username, password, email, age, role, status) VALUES
('admin', 'admin123', 'admin@example.com', 30, '管理员', 1),
('test', '123456', 'test@example.com', 20, '普通用户', 1),
('zhangsan', '123456', 'zhangsan@example.com', 21, '普通用户', 1),
('lisi', '123456', 'lisi@example.com', 22, '普通用户', 1);

-- 用户画像
INSERT INTO user_portrait (user_id, ability_score, personality_trait, development_suggestion, comprehensive_analysis) VALUES
(1, 85, 'ISTJ 稳健实干型', '建议向架构师方向发展，补齐系统设计能力', '综合能力强，逻辑清晰，适合技术管理岗'),
(2, 70, 'ENFP 热情创新型', '建议夯实编程基础，多做项目实战', '有潜力，需加强动手能力'),
(3, 75, 'INTP 逻辑分析型', '建议深入数据方向，掌握机器学习', '分析能力突出，适合数据分析'),
(4, 68, 'ISFJ 踏实细致型', '建议拓展前端技能，增强审美', '细致耐心，适合前端开发');

-- 用户履历
INSERT INTO user_detail (u_id, role_type, education_background, internship_experience, professional_cert, industry_preference) VALUES
(1, '后端开发工程师', '本科-计算机科学与技术', '某互联网公司后端实习6个月', '软件设计师', '互联网/软件'),
(2, '学生', '本科在读-软件工程', '无', NULL, '互联网'),
(3, '学生', '本科在读-数据科学', '某公司数据分析实习3个月', NULL, '金融/互联网'),
(4, '学生', '本科在读-信息管理', '无', NULL, '设计/互联网');

-- 职业
INSERT INTO careers (id,career_name,industry,description,salary_range,demand_trend) VALUES
(1,'前端开发工程师','互联网/软件','负责Web页面和移动端界面开发','8k-20k','高速增长'),
(2,'后端开发工程师','互联网/软件','负责服务器端业务逻辑、API接口开发与数据库设计','10k-25k','高速增长'),
(3,'全栈开发工程师','互联网/软件','同时具备前后端开发能力，独立完成完整Web应用','15k-30k','高速增长'),
(4,'数据分析师','互联网/金融','通过数据挖掘和统计分析为业务决策提供支持','12k-25k','高速增长'),
(5,'AI工程师','人工智能','负责机器学习模型研发、训练和部署','20k-45k','高速增长'),
(6,'UI/UX设计师','互联网/设计','负责产品界面视觉设计和用户体验优化','10k-22k','稳定发展'),
(7,'产品经理','互联网','负责产品规划、需求分析、功能设计和项目推进','15k-35k','稳定发展'),
(8,'测试工程师','互联网/软件','负责软件质量保障，包括功能测试和自动化测试','8k-18k','稳定发展'),
(9,'运维工程师','互联网/软件','负责服务器和网络基础设施维护，保障系统稳定','10k-20k','稳定发展'),
(10,'网络安全工程师','网络安全','负责系统安全防护、漏洞分析、安全策略制定','15k-35k','高速增长'),
(11,'项目经理','各行业','负责项目计划制定、资源协调、进度管控和交付','15k-30k','稳定发展'),
(12,'数据科学家','人工智能','利用统计学和机器学习从大规模数据中提取价值','18k-40k','高速增长'),
(13,'架构师','互联网/软件','负责系统整体技术架构设计，保障高可用可扩展','25k-55k','稳定发展'),
(14,'市场营销专员','各行业','负责品牌推广、营销策划、用户增长等市场工作','6k-15k','稳定发展'),
(15,'运营专员','互联网','负责产品运营、内容运营、用户运营','6k-15k','稳定发展'),
(16,'人力资源经理','各行业','负责招聘、培训、绩效考核、员工关系管理','10k-22k','稳定发展'),
(17,'财务分析师','金融/各行业','负责财务数据分析、预算管理、投资评估','12k-25k','稳定发展'),
(18,'嵌入式工程师','硬件/物联网','负责嵌入式系统软件开发，与硬件紧密结合','10k-22k','高速增长'),
(19,'游戏开发工程师','游戏','负责游戏逻辑、引擎开发，打造高品质游戏体验','12k-30k','高速增长'),
(20,'商务拓展经理','各行业','负责业务合作开拓、客户关系维护、商业谈判','10k-25k','稳定发展');

-- 技能
INSERT INTO skills (id,skill_name,skill_type,category,description,proficiency) VALUES
(1,'HTML/CSS','0','前端技术','Web页面结构与样式设计','熟练'),
(2,'JavaScript','0','前端技术','浏览器端脚本语言，实现交互逻辑','熟练'),
(3,'Vue.js','0','前端技术','渐进式JavaScript框架','熟练'),
(4,'React','0','前端技术','用于构建用户界面的JavaScript库','熟练'),
(5,'Java','0','后端技术','面向对象编程语言，企业级开发首选','熟练'),
(6,'Spring Boot','0','后端技术','Java主流企业级开发框架','熟练'),
(7,'Python','0','编程语言','简洁高效的编程语言，数据科学首选','熟练'),
(8,'MySQL','0','数据库','主流关系型数据库','熟练'),
(9,'Redis','0','数据库','高性能键值缓存数据库','掌握'),
(10,'Docker','0','运维技术','容器化部署工具','掌握'),
(11,'Git','0','开发工具','分布式版本控制系统','熟练'),
(12,'数据分析','0','数据技术','使用统计方法分析数据挖掘业务价值','熟练'),
(13,'机器学习','0','人工智能','让机器从数据中自动学习规律','掌握'),
(14,'深度学习','0','人工智能','基于神经网络的机器学习方法','掌握'),
(15,'Figma','0','设计工具','UI/UX设计主流工具','熟练'),
(16,'UI设计','0','设计技能','用户界面视觉设计','熟练'),
(17,'需求分析','1','产品技能','从用户角度挖掘和整理产品需求','熟练'),
(18,'项目管理','1','管理技能','计划执行监控项目全生命周期','熟练'),
(19,'沟通能力','1','通用技能','清晰表达有效倾听建立共识','熟练'),
(20,'问题解决','1','通用技能','分析问题根因制定有效解决方案','熟练'),
(21,'自动化测试','0','测试技术','使用工具编写测试脚本提升测试效率','掌握'),
(22,'Linux运维','0','运维技术','Linux系统管理与运维','掌握'),
(23,'网络安全','0','安全技术','系统安全防护漏洞分析','掌握'),
(24,'C/C++','0','编程语言','系统级编程语言性能优先','掌握'),
(25,'数据可视化','0','数据技术','将数据转化为图表直观呈现规律','掌握');

-- 职业-技能关联
INSERT INTO career_skills (career_id,skill_id,importance,required_proficiency) VALUES
(1,1,3,'熟练'),(1,2,3,'熟练'),(1,3,3,'熟练'),(1,4,2,'掌握'),(1,11,2,'掌握'),
(2,5,3,'熟练'),(2,6,3,'熟练'),(2,8,3,'熟练'),(2,9,2,'掌握'),(2,10,2,'掌握'),(2,11,2,'掌握'),
(3,1,3,'熟练'),(3,2,3,'熟练'),(3,3,3,'熟练'),(3,5,3,'熟练'),(3,6,3,'熟练'),(3,8,3,'熟练'),(3,11,2,'掌握'),
(4,7,3,'熟练'),(4,12,3,'熟练'),(4,8,3,'熟练'),(4,25,3,'熟练'),(4,20,2,'掌握'),
(5,7,3,'熟练'),(5,13,3,'熟练'),(5,14,3,'掌握'),(5,12,3,'熟练'),(5,8,2,'掌握'),
(6,15,3,'熟练'),(6,16,3,'熟练'),(6,1,2,'掌握'),(6,19,2,'掌握'),
(7,17,3,'熟练'),(7,18,3,'熟练'),(7,19,3,'熟练'),(7,20,3,'熟练'),
(8,21,3,'熟练'),(8,2,2,'掌握'),(8,8,2,'掌握'),(8,20,3,'熟练'),
(9,22,3,'熟练'),(9,10,3,'熟练'),(9,9,3,'掌握'),(9,8,2,'掌握'),
(10,23,3,'熟练'),(10,22,3,'熟练'),(10,20,3,'熟练'),
(11,18,3,'熟练'),(11,19,3,'熟练'),(11,20,3,'熟练'),
(12,7,3,'熟练'),(12,13,3,'熟练'),(12,14,3,'掌握'),(12,12,3,'熟练'),(12,25,3,'熟练'),
(13,5,3,'精通'),(13,6,3,'精通'),(13,8,3,'精通'),(13,9,3,'精通'),(13,10,3,'熟练'),(13,18,3,'熟练'),
(14,19,3,'熟练'),(14,20,2,'掌握'),
(15,12,2,'掌握'),(15,19,3,'熟练'),(15,25,2,'掌握'),
(16,19,3,'熟练'),(16,18,3,'熟练'),
(17,12,3,'熟练'),(17,25,3,'熟练'),(17,8,2,'掌握'),
(18,24,3,'熟练'),(18,22,3,'熟练'),
(19,24,3,'熟练'),(19,2,2,'掌握'),(19,20,2,'掌握'),
(20,19,3,'熟练'),(20,20,3,'熟练'),(20,18,2,'掌握');

-- 学习资源
INSERT INTO resource (resource_name, resource_type, description, cover_url, resource_url, upload_user_id, status) VALUES
('Java零基础入门到精通', '课程', '系统学习Java语法、面向对象与集合框架，适合初学者', NULL, 'https://example.com/java-basic', 1, 1),
('Spring Boot实战开发', '课程', '从零搭建Spring Boot项目，掌握REST接口、MyBatis与部署', NULL, 'https://example.com/springboot', 1, 1),
('Vue3前端开发进阶', '课程', 'Composition API、Vue Router、Pinia 实战', NULL, 'https://example.com/vue3', 1, 1),
('MySQL必知必会', '图书', '关系型数据库设计与SQL优化入门经典', NULL, 'https://example.com/mysql-book', 1, 1),
('Python数据分析实战', '课程', 'Pandas、NumPy、Matplotlib 数据分析实战案例', NULL, 'https://example.com/py-data', 1, 1),
('机器学习入门(吴恩达)', '在线课程', '经典机器学习课程，理论与实战结合', NULL, 'https://example.com/ml-course', 1, 1),
('数据结构与算法', '课程', '常用数据结构与算法刷题指南', NULL, 'https://example.com/algo', 1, 1),
('Linux运维基础', '课程', 'Linux常用命令、Shell脚本与服务管理', NULL, 'https://example.com/linux', 1, 1),
('产品经理方法论', '图书', '需求分析、原型设计与项目管理实践', NULL, 'https://example.com/pm-book', 1, 1),
('UI设计从入门到精通', '课程', 'Figma工具与界面视觉设计规范', NULL, 'https://example.com/ui', 1, 1);

-- 资源-技能关联
INSERT INTO resource_skill_rel (resource_id, skill_id) VALUES
(1,5),(1,6),(2,6),(2,8),(3,2),(3,3),(4,8),(5,7),(5,12),(6,13),(6,14),(7,5),(7,20),(8,22),(9,17),(9,18),(10,15),(10,16);

-- 资源-职业关联
INSERT INTO resource_career_rel (resource_id, career_id) VALUES
(1,2),(1,3),(2,2),(2,3),(3,1),(3,3),(4,2),(4,4),(5,4),(5,12),(6,5),(6,12),(7,2),(7,3),(8,9),(8,10),(9,7),(9,11),(10,6);

SELECT '建库与种子数据完成' AS status;
