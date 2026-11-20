CREATE TABLE IF NOT EXISTS unified_feature_snapshot (
    id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    career_name VARCHAR(255) NOT NULL,
    dim_scores_json TEXT,
    assessment_text TEXT,
    ability_tags_json TEXT,
    trace_count INT DEFAULT 0,
    model_provider VARCHAR(64) DEFAULT '',
    model_name VARCHAR(128) DEFAULT '',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id),
    INDEX idx_created_at (created_at)
);

CREATE TABLE IF NOT EXISTS unified_decision_log (
    id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    feature_snapshot_id INT NOT NULL,
    decision_version VARCHAR(64) DEFAULT '',
    career_type VARCHAR(64) DEFAULT '',
    ahp_match_score DECIMAL(10,2) DEFAULT 0,
    recommended_top_skill VARCHAR(255) DEFAULT '',
    base_reward DECIMAL(10,2) DEFAULT 0,
    enhanced_reward DECIMAL(10,2) DEFAULT 0,
    policy_arm VARCHAR(64) DEFAULT '',
    policy_reward DECIMAL(10,3) DEFAULT 0,
    observed_reward DECIMAL(10,3) DEFAULT 0,
    feedback_applied TINYINT DEFAULT 0,
    decision_json LONGTEXT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id),
    INDEX idx_feature_snapshot_id (feature_snapshot_id),
    INDEX idx_decision_version (decision_version),
    INDEX idx_feedback_applied (feedback_applied),
    INDEX idx_created_at (created_at)
);

CREATE TABLE IF NOT EXISTS unified_policy_stat (
    id INT PRIMARY KEY AUTO_INCREMENT,
    policy_arm VARCHAR(64) NOT NULL UNIQUE,
    pull_count INT NOT NULL DEFAULT 0,
    avg_reward DECIMAL(10,3) NOT NULL DEFAULT 0,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);
