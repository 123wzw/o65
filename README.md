# 多人在线战术推演游戏系统

## 项目概述

这是一个基于事件溯源（Event Sourcing）架构的多人在线战术推演游戏系统。系统采用微服务架构，支持10人以上同局推演，包含完整的战斗计算引擎、AI托管、实时观战和回放功能。

## 技术架构

### 整体架构图

```
┌─────────────────────────────────────────────────────────────────────────┐
│                              前端 (React + PixiJS)                       │
│  ┌──────────┐  ┌────────────┐  ┌───────────┐  ┌──────────────────┐    │
│  │ 地图渲染 │  │ 单位动画系统│  │ Fog-of-War│  │ 实时观战/回放系统 │    │
│  └──────────┘  └────────────┘  └───────────┘  └──────────────────┘    │
└─────────────────────────────────┬───────────────────────────────────────┘
                                  │ WebSocket/STOMP
┌─────────────────────────────────┴───────────────────────────────────────┐
│                              后端 (Spring Boot)                         │
│  ┌──────────────┐  ┌──────────────┐  ┌─────────────┐  ┌──────────────┐ │
│  │  事件溯源核心  │  │ 战斗计算引擎  │  │ 回合制同步  │  │ 实时通信模块  │ │
│  └──────────────┘  └──────────────┘  └─────────────┘  └──────────────┘ │
└─────────────┬───────────────────┬───────────────────────┬───────────────┘
              │                   │                       │
┌─────────────▼──────┐  ┌────────▼─────────┐  ┌──────────▼──────────┐
│ PostgreSQL (事件库)│  │ Redis (状态快照) │  │  AI Bot 托管服务   │
└────────────────────┘  └──────────────────┘  └─────────────────────┘
                                                           │
                                              ┌────────────▼────────────┐
                                              │     回放引擎服务        │
                                              │ (回放/快进/暂停/倒放)   │
                                              └─────────────────────────┘
```

## 模块说明

### 1. Backend (后端服务)
- **端口**: 8080
- **核心功能**:
  - 事件溯源架构：记录所有战术实体的状态变更事件
  - 战斗计算引擎：弹道计算、视野计算、伤害计算
  - 回合制同步机制：玩家行动队列、超时检测
  - WebSocket/STOMP实时通信
  - JWT安全认证

**关键包结构**:
- `com.tacticalwargame.domain` - 领域模型和事件
- `com.tacticalwargame.application` - 应用服务（战斗引擎、游戏管理）
- `com.tacticalwargame.infrastructure` - 基础设施（存储、通信、安全）
- `com.tacticalwargame.interfaces` - API控制器和DTO

### 2. Frontend (前端应用)
- **端口**: 3000
- **核心功能**:
  - PixiJS战场地图渲染
  - 单位动画系统（移动、攻击、受伤）
  - Fog-of-War视野渲染（三级可见度）
  - 实时观战模式（回放、快进、暂停）
  - Redux状态管理

**关键模块**:
- `src/game/` - PixiJS渲染引擎
- `src/services/` - API和WebSocket服务
- `src/components/` - React UI组件
- `src/hooks/` - 自定义Hooks

### 3. AI Bot (AI托管服务)
- **端口**: 8081
- **核心功能**:
  - 三级难度Bot（简单、中等、困难）
  - 启发式评估函数
  - A*路径规划算法
  - 多Bot并发托管（每个Bot独立线程）
  - 决策超时保护

### 4. Replay Engine (回放引擎)
- **端口**: 8082
- **核心功能**:
  - 事件回放与状态重建
  - 快照+增量快速跳转
  - 播放速度控制（0.25x ~ 8x）
  - 倒放支持
  - 多视角切换
  - 回放导出（JSON/CSV/视频）

## 核心特性

### 事件溯源架构
所有战术实体（单位、地形、天气）的状态变更都通过事件记录存储在PostgreSQL中，当前状态快照存储在Redis中。支持完整的状态审计和历史回溯。

### 战斗计算引擎
- **弹道计算**: Bresenham直线算法，障碍物检测
- **视野计算**: 视线检测、地形阻挡、可见度分级
- **伤害计算**: 攻击力、防御力、地形加成、天气影响、暴击系统

### Fog-of-War 系统
三级可见度：
- `visible` - 当前可见
- `explored` - 已探索但不可见
- `hidden` - 未探索区域

### 实时观战模式
- 支持无延迟观战和延迟观战
- 播放控制：播放/暂停/快进/快退
- 关键事件标记点跳转
- 多玩家视角切换

## 快速开始

### 环境要求
- Docker & Docker Compose
- Java 17+ (本地开发)
- Node.js 18+ (本地开发)
- Maven 3.9+ (本地开发)

### 使用 Docker Compose 启动

```bash
# 1. 复制环境变量配置
cp .env.example .env

# 2. 启动所有服务
docker-compose up -d

# 3. 查看服务状态
docker-compose ps

# 4. 查看日志
docker-compose logs -f backend

# 5. 停止服务
docker-compose down
```

### 本地开发

#### 启动基础设施
```bash
# 只启动PostgreSQL和Redis
docker-compose up -d postgres redis
```

#### 构建后端
```bash
cd backend
mvn clean compile
mvn spring-boot:run
```

#### 构建AI Bot服务
```bash
cd ai-bot
mvn clean compile
mvn spring-boot:run
```

#### 构建回放引擎
```bash
cd replay-engine
mvn clean compile
mvn spring-boot:run
```

#### 启动前端
```bash
cd frontend
npm install
npm run dev
```

### 访问地址
- 前端应用: http://localhost:3000
- 后端API: http://localhost:8080/api
- Swagger文档: http://localhost:8080/swagger-ui.html
- 回放引擎API: http://localhost:8082/api

## API 说明

### 认证接口
```
POST /api/auth/login          # 登录
POST /api/auth/refresh        # 刷新令牌
POST /api/auth/logout         # 登出
```

### 游戏管理接口
```
POST   /api/games             # 创建游戏
GET    /api/games             # 获取游戏列表
GET    /api/games/{id}        # 获取游戏详情
POST   /api/games/{id}/join   # 加入游戏
POST   /api/games/{id}/start  # 开始游戏
```

### 单位操作接口
```
GET    /api/units/{gameId}                 # 获取游戏中的单位
POST   /api/units/{unitId}/move            # 移动单位
POST   /api/units/{unitId}/attack          # 攻击单位
GET    /api/units/{unitId}/reachable       # 获取可达位置
GET    /api/units/{unitId}/visible-enemies # 获取可见敌人
```

### 回放接口
```
GET    /api/replays                        # 获取回放列表
GET    /api/replays/{gameId}               # 获取回放元数据
GET    /api/replays/{gameId}/events        # 获取回放事件
POST   /api/replays/{gameId}/export        # 导出回放
```

## WebSocket 订阅主题

```
# 游戏事件
/subscribe/game/{gameId}/events            # 游戏事件广播
/subscribe/game/{gameId}/units             # 单位状态更新
/subscribe/game/{gameId}/turn              # 回合信息

# 玩家相关
/subscribe/user/{userId}/notifications     # 个人通知
/subscribe/user/{userId}/messages          # 私人消息

# 观战
/subscribe/replay/{replayId}/events        # 回放事件
/subscribe/replay/{replayId}/state         # 回放状态
```

## 配置说明

### 后端配置 (application.yml)
```yaml
server:
  port: 8080

spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/tactical_wargame
    username: tactical
    password: tactical123
  data:
    redis:
      host: localhost
      port: 6379
      password: redis123

snapshot:
  event-threshold: 50       # 每50个事件创建快照
  time-interval-ms: 600000  # 每10分钟创建快照

turn:
  time-limit-ms: 120000     # 每回合2分钟
  max-players: 10           # 最大玩家数
```

### AI Bot配置
```yaml
ai-bot:
  bot:
    max-instances: 20
    decision-timeout-ms: 3000
  difficulty:
    easy:
      randomness-factor: 0.8
      look-ahead-depth: 1
    hard:
      randomness-factor: 0.1
      look-ahead-depth: 3
```

### 回放引擎配置
```yaml
replay:
  engine:
    snapshot-interval: 100
    event-page-size: 1000
    max-sessions: 100
    session-timeout-minutes: 30
  playback:
    min-speed: 0.25
    max-speed: 8.0
    default-speed: 1.0
```

## 数据库设计

### 事件存储表 (event_store)
```sql
CREATE TABLE event_store (
    id BIGSERIAL PRIMARY KEY,
    aggregate_id VARCHAR(36) NOT NULL,
    aggregate_type VARCHAR(100) NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    event_payload JSONB NOT NULL,
    version BIGINT NOT NULL,
    timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    metadata JSONB
);
CREATE INDEX idx_event_aggregate ON event_store(aggregate_id, version);
```

### 状态快照表 (replay_state_snapshots)
```sql
CREATE TABLE replay_state_snapshots (
    id BIGSERIAL PRIMARY KEY,
    game_id VARCHAR(36) NOT NULL,
    event_sequence BIGINT NOT NULL,
    event_timestamp TIMESTAMP NOT NULL,
    turn_number INTEGER NOT NULL,
    state_data JSONB NOT NULL,
    checksum VARCHAR(64),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

## 扩展性说明

### 新增单位类型
1. 在 `UnitType` 枚举中添加新类型
2. 在 `DamageCalculator` 中配置克制关系
3. 在前端 `unit.ts` 中添加视觉配置

### 新增Bot难度
1. 继承 `BaseBot` 实现新的Bot类
2. 在 `BotFactory` 中注册
3. 在 `BotDifficulty` 枚举中添加

### 新增事件类型
1. 继承 `DomainEvent` 创建事件类
2. 在聚合根中添加 `handle` 方法
3. 在 `IncrementalStateUpdater` 中添加处理逻辑
4. 在前端添加事件处理器

## 性能优化

- **事件分页加载**: 回放时分页加载事件，避免内存溢出
- **快照机制**: 定期创建状态快照，加快状态重建
- **LRU缓存**: 热点数据使用Redis缓存
- **异步处理**: 战斗计算、AI决策使用异步线程池
- **连接池**: 数据库和Redis连接池优化

## 监控与运维

- 应用日志: `./<module>/logs/` 目录
- 健康检查: `/actuator/health`
- 指标监控: `/actuator/prometheus`
- Bot性能指标: 决策时间、超时次数、难度分布

## 许可证

MIT License

## 贡献

欢迎提交Issue和Pull Request！
