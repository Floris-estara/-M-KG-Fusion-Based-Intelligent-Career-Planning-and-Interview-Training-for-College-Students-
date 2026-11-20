-- 用户职业快照（JSON 汇总，供首页/画像大屏快速读取）
-- 用户职业事件时间线（按事件追加，便于审计与成长轨迹）
-- 在库 coursedesign202312010708 执行一次即可

CREATE TABLE IF NOT EXISTS user_career_snapshot (
  user_id INT NOT NULL PRIMARY KEY COMMENT '用户ID',
  snapshot_json JSON NOT NULL COMMENT '汇总快照：initialPortrait、lastAssessment、lastInterview、learning 等分块',
  schema_version VARCHAR(16) NOT NULL DEFAULT 'v1' COMMENT '快照结构版本',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_updated (updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户职业数据汇总快照';

CREATE TABLE IF NOT EXISTS user_career_event (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  user_id INT NOT NULL,
  event_type VARCHAR(64) NOT NULL COMMENT '见 CareerTimelineEventType 常量',
  ref_type VARCHAR(32) NULL COMMENT '关联业务类型：assessment、interview、plan、user',
  ref_id VARCHAR(64) NULL COMMENT '关联业务主键',
  payload_json JSON NULL COMMENT '事件载荷',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_user_created (user_id, created_at),
  KEY idx_event_type (event_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户职业相关事件时间线';
