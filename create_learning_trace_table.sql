CREATE TABLE IF NOT EXISTS learning_trace (
    id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    plan_id INT NOT NULL,
    decision_log_id INT DEFAULT NULL,
    decision_version VARCHAR(64) DEFAULT '',
    task_title VARCHAR(255) DEFAULT '',
    event_type VARCHAR(64) NOT NULL,
    progress INT DEFAULT 0,
    status INT DEFAULT 0,
    resource_url VARCHAR(512) DEFAULT '',
    meta_json TEXT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id),
    INDEX idx_plan_id (plan_id),
    INDEX idx_decision_log_id (decision_log_id),
    INDEX idx_decision_version (decision_version),
    INDEX idx_created_at (created_at)
);
