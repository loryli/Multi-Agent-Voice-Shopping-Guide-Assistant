# 🛒 JC Voice Shopping — 多 Agent 语音导购助手

基于 **Spring Boot 4.0 + Multi-Agent 架构** 的智能语音购物助手，支持实时语音对话、多轮意图理解、个性化商品推荐、订单流转等功能。

## 🏗️ 技术栈

| 层级 | 技术 |
|------|------|
| 框架 | Spring Boot 4.0.5, Java 21 |
| 数据库 | PostgreSQL 13 + pgvector（向量检索） |
| 缓存 | Redis（缓存 / 会话 / 短期记忆） |
| LLM | 通义千问 (qwen-max / qwen-turbo) via DashScope |
| Agent 框架 | AgentScope + Spring AI Alibaba |
| 语音 | DashScope ASR（语音识别）+ TTS（语音合成），实时流式 |
| 认证 | Sa-Token |
| 通信 | WebSocket（实时语音）、REST API |
| 监控 | Micrometer + Prometheus + Actuator |

## 🧠 多 Agent 架构

```
用户语音 → ASR → IntentAgent（意图识别）
                   ├─ Chitchat  → EmotionAgent → TTS
                   ├─ Recommend → RecommendAgent（多路召回 + 重排序）→ TTS
                   ├─ Order     → 购物车 → 下单确认 → TTS
                   ├─ FAQ       → pgvector 语义检索 → TTS
                   └─ Clarify   → ClarifyAgent（反问补全）→ TTS
```

| Agent | 职责 |
|-------|------|
| **IntentAgent** | 意图分类（闲聊 / 推荐 / 下单 / FAQ / 澄清） |
| **EmotionAgent** | 情绪识别与话术风格调整 |
| **RecommendAgent** | 多路并行召回 + 画像重排序 + 推荐理由生成 |
| **ClarifyAgent** | 信息不足时反问补全（价格 / 品类 / 品牌） |
| **PerspectiveAgent** | 多视角话术生成（专业导购 / 闺蜜推荐等） |

## 📦 项目结构

```
src/main/java/com/jichi/voiceshopping/
├── agent/           # Agent 定义与工厂
│   ├── intent/      # 意图识别 Agent
│   ├── emotion/     # 情绪识别 Agent
│   ├── recommend/   # 推荐 Agent
│   ├── clarify/     # 澄清反问 Agent
│   └── perspective/ # 多视角话术 Agent
├── config/          # Spring 配置（Redis, AgentScope, WebSocket...）
├── controller/      # REST 接口 + WebSocket Handler
├── dto/             # 数据传输对象
├── entity/          # JPA 实体（商品 / 订单 / 用户画像 / 会话...）
├── event/           # Spring 事件（用户发言事件 → 预热 / 审计）
├── memory/          # 记忆系统（短期 Redis + 长期 PG）
├── repository/      # 数据访问层
├── security/        # 认证鉴权（Sa-Token）
├── service/         # 核心业务逻辑
│   ├── OrchestratorService    # 主控编排器
│   ├── UserProfileService     # 用户画像
│   ├── ParallelRecommendService # 多路并行推荐
│   ├── OrderService           # 订单流转
│   ├── EmbeddingService       # 文本向量化
│   ├── ProductVectorService   # 商品向量检索
│   └── ...
└── voice/           # 语音服务（ASR / TTS / 语句聚合）
```

## 🚀 快速启动

### 环境要求

- JDK 21+
- PostgreSQL 13+（需安装 pgvector 扩展）
- Redis 7+
- Maven 3.8+

### 1. 初始化数据库

```sql
-- 启用 pgvector 扩展
CREATE EXTENSION IF NOT EXISTS vector;

-- 创建数据库
CREATE DATABASE jc_voice_shopping;
```

### 2. 配置

```bash
# 环境变量（生产部署）
export DB_PASSWORD=your_db_password
export REDIS_PASSWORD=your_redis_password
export DASHSCOPE_API_KEY=sk-your-api-key

# 或本地开发：创建 application-local.yml 存放真实密码（已加入 .gitignore）
```

### 3. 启动

```bash
mvn spring-boot:run
# 或
java -jar target/jc-voice-shopping-1.0-SNAPSHOT.jar
```

服务启动后访问 `http://localhost:8080`。

## 🔑 核心功能

### 语音购物流程

```
1. 用户语音输入
2. ASR 实时转文字
3. IntentAgent 意图识别
4. → 推荐：向量检索 + 画像排序 → TTS 播报
5. → 下单：生成预览 → 用户确认 → 扣库存 → 写订单
6. 事件驱动：画像预热 / 行为记录 / 长期记忆回流
```

### 用户画像

- **静态画像**：性别、年龄、身高体重、肤质、消费区间
- **动态画像**：品类偏好、品牌偏好、近期浏览/购买、价格敏感度
- **缓存策略**：Redis `@Cacheable` 缓存 30 分钟

### 订单流转

```
preview（生成预览单） → confirm（确认下单，扣库存，写库）
  → 事件发布 → 长期记忆回流（画像更新）
```

### 多商家数据隔离

基于 Session 粒度的 `allowedMerchantIds`，推荐和下单仅对授权商家可见。

### 合规检查

- 敏感词过滤
- 绝对化用语检测（"最好""第一""绝对"等）

## 📡 主要接口

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/v1/session/start` | POST | 创建会话 |
| `/api/v1/chat` | POST | 文本对话 |
| `/api/v1/voice/ws` | WebSocket | 实时语音通道 |
| `/api/v1/products/search` | GET | 商品搜索 |
| `/api/v1/order/preview` | POST | 预览订单 |
| `/api/v1/order/confirm` | POST | 确认下单 |
| `/api/v1/faq/search` | GET | FAQ 语义检索 |
| `/actuator/health` | GET | 健康检查 |

## 🔧 关键配置项

| 配置项 | 说明 | 默认值 |
|--------|------|--------|
| `agentscope.dashscope.api-key` | 通义千问 API Key | 必填 |
| `voice-shopping.llm.main-model` | 主对话模型 | `qwen-max` |
| `voice-shopping.session.ttl-minutes` | 会话过期时间 | 30 分钟 |
| `voice-shopping.vector.product-topk` | 向量检索 TopK | 20 |
| `spring.cache.redis.time-to-live` | 缓存 TTL | 30 分钟 |
