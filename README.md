# AI 电商智能导购系统

> 多轮召回 → RRF 融合 → LLM 生成结构化推荐卡片
> 技术栈：Spring Boot 3 + Redis Stack（RediSearch 向量+全文双索引）+ DeepSeek API + MySQL

## 解决什么问题

电商用户用自然语言提"预算 5000 想买个能打游戏的笔记本"，传统关键词搜索答不准（可能漏掉"游戏"这个模糊意图）。

本项目实现**三路召回**：
1. **参数过滤**：价格区间、CPU/GPU 型号（结构化过滤，精准）
2. **向量语义召回**：BGE-M3 向量化用户 query → Redis HNSW 索引 top-20（召回模糊意图）
3. **热门硬召回**：近 7 天销量 top-N 商品（兜底不漏）

三路结果 → **RRF 融合**（k=60）→ DeepSeek 生成结构化推荐卡片（封面 + 参数对比 + 推荐理由）

## MVP 功能（14 天）

### API
| 方法 | 路径 | 功能 |
|---|---|---|
| POST | `/api/search` | 用户 query（如"预算 5000 轻薄本"）→ 返回推荐卡片列表 |
| GET | `/api/product/{sku}` | 商品详情 |
| POST | `/api/eval/run` | 跑评测集（200 条 QA）→ 命中率报告 |
| GET | `/api/health` | 服务健康检查 |

### 核心链路
```
用户 query
  ↓
意图解析（参数提取 + 向量化）
  ↓
参数过滤（Redis 全文索引）+ 向量召回（Redis HNSW）+ 热门召回
  ↓
RRF(k=60) 融合排序
  ↓
top-5 商品 + 用户 query → DeepSeek 生成推荐理由
  ↓
返回结构化卡片
```

### 面试能讲的亮点
1. **为什么选 RediSearch 不选 Milvus**：万级 chunk 用不上分布式分片，省运维成本；什么时候该换专用向量库（百万级以上）
2. **RRF k 值调优**：k=60 是在"召回率 vs 排序质量"之间的取舍
3. **工程兜底**：大模型超时分段设置、幂等请求 ID、熔断降级返回热门商品
4. **评测体系**：自建 200 条 QA 评测集，对标团队"同源同分布"构建原则

## 项目结构
```
ai-shopping-guide/
├── pom.xml
├── README.md
├── start.bat
├── src/main/java/.../shopping/
│   ├── ShoppingGuideApplication.java
│   ├── controller/SearchController.java
│   ├── controller/EvalController.java
│   ├── service/RecallService.java        # 三路召回
│   ├── service/RrfService.java           # RRF 融合
│   ├── service/CardService.java          # LLM 生成推荐卡片
│   ├── service/IndexService.java         # 商品入库 + Redis 双索引构建
│   ├── repository/ProductRepository.java
│   ├── entity/Product.java
│   ├── entity/EvalQuery.java
│   └── dto/SearchRequest.java / RecommendCard.java
└── src/main/resources/
    └── application.yml
```

## 数据来源
- 公开电商数据集（如 Amazon Reviews 子集 + 手机/笔记本产品规格表）
- 不需要爬联想内部数据
