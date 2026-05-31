-- 事件存储表
CREATE TABLE IF NOT EXISTS event_store (
    id BIGSERIAL PRIMARY KEY,
    aggregate_id VARCHAR(36) NOT NULL,
    aggregate_type VARCHAR(100) NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    event_payload JSONB NOT NULL,
    version BIGINT NOT NULL,
    timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    metadata JSONB
);

CREATE INDEX IF NOT EXISTS idx_event_aggregate ON event_store(aggregate_id, version);
CREATE INDEX IF NOT EXISTS idx_event_type ON event_store(event_type);
CREATE INDEX IF NOT EXISTS idx_event_timestamp ON event_store(timestamp);

-- 回放元数据表
CREATE TABLE IF NOT EXISTS replay_metadata (
    id BIGSERIAL PRIMARY KEY,
    game_id VARCHAR(36) NOT NULL UNIQUE,
    game_name VARCHAR(200),
    player_ids VARCHAR(36)[] NOT NULL DEFAULT '{}',
    player_names VARCHAR(100)[] NOT NULL DEFAULT '{}',
    start_time TIMESTAMP NOT NULL,
    end_time TIMESTAMP,
    total_turns INTEGER DEFAULT 0,
    total_events INTEGER DEFAULT 0,
    winner_id VARCHAR(36),
    map_name VARCHAR(100),
    game_mode VARCHAR(50),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_replay_game_id ON replay_metadata(game_id);
CREATE INDEX IF NOT EXISTS idx_replay_start_time ON replay_metadata(start_time);
CREATE INDEX IF NOT EXISTS idx_replay_player_ids ON replay_metadata(player_ids);

-- 回放索引表
CREATE TABLE IF NOT EXISTS replay_index (
    id BIGSERIAL PRIMARY KEY,
    game_id VARCHAR(36) NOT NULL,
    event_id BIGINT NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    event_timestamp TIMESTAMP NOT NULL,
    turn_number INTEGER NOT NULL,
    player_id VARCHAR(36),
    unit_id VARCHAR(36),
    is_key_event BOOLEAN DEFAULT FALSE,
    event_description VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_replay_index_game_id ON replay_index(game_id);
CREATE INDEX IF NOT EXISTS idx_replay_index_turn ON replay_index(game_id, turn_number);
CREATE INDEX IF NOT EXISTS idx_replay_index_key_event ON replay_index(game_id, is_key_event);
CREATE INDEX IF NOT EXISTS idx_replay_index_timestamp ON replay_index(game_id, event_timestamp);

-- 状态快照表
CREATE TABLE IF NOT EXISTS replay_state_snapshots (
    id BIGSERIAL PRIMARY KEY,
    game_id VARCHAR(36) NOT NULL,
    event_sequence BIGINT NOT NULL,
    event_timestamp TIMESTAMP NOT NULL,
    turn_number INTEGER NOT NULL,
    state_data JSONB NOT NULL,
    checksum VARCHAR(64),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_snapshot_game_id ON replay_state_snapshots(game_id, event_sequence);
CREATE INDEX IF NOT EXISTS idx_snapshot_turn ON replay_state_snapshots(game_id, turn_number);

-- 回放事件表（完整事件副本，便于回放查询）
CREATE TABLE IF NOT EXISTS replay_events (
    id BIGSERIAL PRIMARY KEY,
    game_id VARCHAR(36) NOT NULL,
    event_sequence BIGINT NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    event_timestamp TIMESTAMP NOT NULL,
    turn_number INTEGER NOT NULL,
    payload_class VARCHAR(255) NOT NULL,
    payload JSONB NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_replay_events_game_id ON replay_events(game_id, event_sequence);
CREATE INDEX IF NOT EXISTS idx_replay_events_type ON replay_events(game_id, event_type);
CREATE INDEX IF NOT EXISTS idx_replay_events_turn ON replay_events(game_id, turn_number);
CREATE INDEX IF NOT EXISTS idx_replay_events_timestamp ON replay_events(game_id, event_timestamp);

-- 玩家表
CREATE TABLE IF NOT EXISTS players (
    id VARCHAR(36) PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    display_name VARCHAR(100),
    email VARCHAR(100),
    avatar_url VARCHAR(500),
    rating INTEGER DEFAULT 1000,
    total_games INTEGER DEFAULT 0,
    wins INTEGER DEFAULT 0,
    losses INTEGER DEFAULT 0,
    draws INTEGER DEFAULT 0,
    is_online BOOLEAN DEFAULT FALSE,
    last_login TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_players_username ON players(username);
CREATE INDEX IF NOT EXISTS idx_players_rating ON players(rating);
CREATE INDEX IF NOT EXISTS idx_players_online ON players(is_online);

-- 游戏表
CREATE TABLE IF NOT EXISTS games (
    id VARCHAR(36) PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    host_id VARCHAR(36) NOT NULL REFERENCES players(id),
    map_name VARCHAR(100) NOT NULL,
    game_mode VARCHAR(50) NOT NULL DEFAULT 'MULTIPLAYER',
    max_players INTEGER NOT NULL DEFAULT 10,
    current_players INTEGER NOT NULL DEFAULT 1,
    turn_time_limit INTEGER NOT NULL DEFAULT 120,
    status VARCHAR(20) NOT NULL DEFAULT 'WAITING',
    current_turn INTEGER DEFAULT 0,
    current_player_id VARCHAR(36),
    turn_start_time TIMESTAMP,
    winner_id VARCHAR(36),
    started_at TIMESTAMP,
    ended_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_games_status ON games(status);
CREATE INDEX IF NOT EXISTS idx_games_host ON games(host_id);
CREATE INDEX IF NOT EXISTS idx_games_created ON games(created_at DESC);

-- 游戏玩家关联表
CREATE TABLE IF NOT EXISTS game_players (
    id BIGSERIAL PRIMARY KEY,
    game_id VARCHAR(36) NOT NULL REFERENCES games(id) ON DELETE CASCADE,
    player_id VARCHAR(36) NOT NULL REFERENCES players(id),
    team_id INTEGER NOT NULL DEFAULT 1,
    is_ai BOOLEAN DEFAULT FALSE,
    ai_difficulty VARCHAR(20),
    is_ready BOOLEAN DEFAULT FALSE,
    joined_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(game_id, player_id)
);

CREATE INDEX IF NOT EXISTS idx_game_players_game ON game_players(game_id);
CREATE INDEX IF NOT EXISTS idx_game_players_player ON game_players(player_id);

-- 游戏序列号表（用于保证事件顺序的原子性）
CREATE TABLE IF NOT EXISTS game_sequences (
    game_id UUID PRIMARY KEY,
    version BIGINT NOT NULL DEFAULT 0,
    next_sequence_number BIGINT NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_game_sequences_game_id ON game_sequences(game_id);

-- 刷新updated_at的触发器函数
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- 为需要自动更新updated_at的表创建触发器
DROP TRIGGER IF EXISTS update_players_updated_at ON players;
CREATE TRIGGER update_players_updated_at
    BEFORE UPDATE ON players
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

DROP TRIGGER IF EXISTS update_games_updated_at ON games;
CREATE TRIGGER update_games_updated_at
    BEFORE UPDATE ON games
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

DROP TRIGGER IF EXISTS update_game_sequences_updated_at ON game_sequences;
CREATE TRIGGER update_game_sequences_updated_at
    BEFORE UPDATE ON game_sequences
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

-- 事件存储表的唯一约束，防止序列号重复
ALTER TABLE event_store DROP CONSTRAINT IF EXISTS uk_event_store_game_sequence;
ALTER TABLE event_store ADD CONSTRAINT uk_event_store_game_sequence 
    UNIQUE (game_id, sequence_number);

-- 弹幕评论表
CREATE TABLE IF NOT EXISTS bullet_comments (
    id BIGSERIAL PRIMARY KEY,
    game_id VARCHAR(36) NOT NULL,
    player_id VARCHAR(36) NOT NULL,
    player_name VARCHAR(100) NOT NULL,
    content VARCHAR(500) NOT NULL,
    timestamp BIGINT NOT NULL,
    turn_number INTEGER NOT NULL,
    position_x INTEGER,
    position_y INTEGER,
    is_spectator BOOLEAN DEFAULT TRUE,
    is_key_comment BOOLEAN DEFAULT FALSE,
    likes INTEGER DEFAULT 0,
    color VARCHAR(20) DEFAULT '#ffffff',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_bullet_game_id ON bullet_comments(game_id, timestamp);
CREATE INDEX IF NOT EXISTS idx_bullet_turn ON bullet_comments(game_id, turn_number);
CREATE INDEX IF NOT EXISTS idx_bullet_player ON bullet_comments(player_id);
CREATE INDEX IF NOT EXISTS idx_bullet_key ON bullet_comments(game_id, is_key_comment);

-- 玩家AI对战历史表
CREATE TABLE IF NOT EXISTS player_ai_history (
    id BIGSERIAL PRIMARY KEY,
    player_id VARCHAR(36) NOT NULL,
    ai_difficulty VARCHAR(20) NOT NULL,
    game_id VARCHAR(36) NOT NULL,
    game_mode VARCHAR(50) NOT NULL,
    result VARCHAR(10) NOT NULL,
    turns INTEGER DEFAULT 0,
    player_units_destroyed INTEGER DEFAULT 0,
    ai_units_destroyed INTEGER DEFAULT 0,
    player_damage_dealt INTEGER DEFAULT 0,
    ai_damage_dealt INTEGER DEFAULT 0,
    aggressiveness_score DOUBLE PRECISION DEFAULT 0,
    cooperation_score DOUBLE PRECISION DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_ai_history_player ON player_ai_history(player_id, ai_difficulty);
CREATE INDEX IF NOT EXISTS idx_ai_history_result ON player_ai_history(player_id, result);

-- AI难度配置表
CREATE TABLE IF NOT EXISTS ai_difficulty_config (
    id BIGSERIAL PRIMARY KEY,
    difficulty_level VARCHAR(20) NOT NULL UNIQUE,
    aggressiveness_base DOUBLE PRECISION NOT NULL DEFAULT 0.5,
    cooperation_base DOUBLE PRECISION NOT NULL DEFAULT 0.5,
    decision_speed_ms INTEGER NOT NULL DEFAULT 1000,
    vision_bonus INTEGER NOT NULL DEFAULT 0,
    damage_bonus DOUBLE PRECISION NOT NULL DEFAULT 1.0,
    defense_bonus DOUBLE PRECISION NOT NULL DEFAULT 1.0,
    allow_flanking BOOLEAN DEFAULT FALSE,
    allow_encirclement BOOLEAN DEFAULT FALSE,
    allow_focus_fire BOOLEAN DEFAULT FALSE,
    allow_retreat BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX IF NOT EXISTS idx_ai_config_level ON ai_difficulty_config(difficulty_level);

-- 插入默认AI难度配置
INSERT INTO ai_difficulty_config (
    difficulty_level, aggressiveness_base, cooperation_base, decision_speed_ms,
    vision_bonus, damage_bonus, defense_bonus,
    allow_flanking, allow_encirclement, allow_focus_fire, allow_retreat
) VALUES 
    ('EASY', 0.3, 0.2, 2000, 0, 0.8, 1.2, false, false, false, true),
    ('NORMAL', 0.5, 0.5, 1000, 0, 1.0, 1.0, false, false, true, true),
    ('HARD', 0.7, 0.7, 500, 1, 1.1, 1.0, true, false, true, true),
    ('EXPERT', 0.85, 0.85, 200, 2, 1.2, 0.9, true, true, true, false),
    ('LEGENDARY', 0.95, 0.95, 100, 3, 1.3, 0.8, true, true, true, false)
ON CONFLICT (difficulty_level) DO NOTHING;
