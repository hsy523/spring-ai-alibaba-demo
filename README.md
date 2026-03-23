# 💰 现金流波动率分析 Agent

基于 **Spring AI + ReAct Agent 模式 + Flux&lt;ServerSentEvent&gt;** 的智能财务分析系统。

## 🏗️ 架构设计

### ReAct Agent 模式

```
ReAct (Reasoning + Acting) 循环:
┌─────────────────────────────────────────────────────────┐
│  Thought: Agent 理解任务，规划执行步骤                     │
│     ↓                                                   │
│  Action: 调用 Tool 执行具体操作                          │
│     ↓                                                   │
│  Observation: 观察 Tool 返回结果                         │
│     ↓                                                   │
│  (循环直到完成)                                          │
└─────────────────────────────────────────────────────────┘
```

**本项目的4步分析流程：**
```
步骤1: Thought("需要查询现金流科目")
       ↓
       Action: queryCashflowAccounts
       ↓
       Observation: 获取到3个科目数据
       
步骤2: Thought("检查波动率，筛选异常科目")
       ↓
       Action: checkFluctuationRate
       ↓
       Observation: 发现X个异常科目（或无异常直接结束）
       
步骤3: Thought("获取异常科目的交易明细")
       ↓
       Action: queryTransactionDetails
       ↓
       Observation: 获取并过滤关联交易
       
步骤4: Thought("按场景分类汇总")
       ↓
       Action: classifyAndSummarize
       ↓
       Observation: 得到各场景的波动分析
       
完成: 生成最终结论
```

### 技术架构

```
┌────────────────────────────────────────────────────────────┐
│  前端 (HTML/JS)                                            │
│  - Fetch API + ReadableStream                              │
│  - 实时显示 Thought/Action/Observation                     │
└───────────────────────┬────────────────────────────────────┘
                        │ HTTP + SSE
┌───────────────────────▼────────────────────────────────────┐
│  后端 (Spring Boot 3.2 + WebFlux)                          │
│                                                            │
│  AnalysisController                                        │
│       ↓                                                    │
│  Flux<ServerSentEvent<AgentEvent>>                         │
│       ↓                                                    │
│  ReactAgentService (手动实现 ReAct 模式)                    │
│       ↓                                                    │
│  4个 Function Tool (Spring AI Function Calling)            │
│       ↓                                                    │
│  Kimi (Moonshot AI) via spring-ai-starter-model-openai     │
└────────────────────────────────────────────────────────────┘
```

## 🚀 快速开始

### 1. 配置 Kimi API Key

打开 `src/main/resources/application.properties`：

```properties
# 请替换为你的 Kimi API Key
spring.ai.openai.api-key=sk-xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
# Kimi API 地址
spring.ai.openai.base-url=https://api.moonshot.cn
# 使用的模型
spring.ai.openai.chat.options.model=kimi-k2.5
# 温度参数
spring.ai.openai.chat.options.temperature=0.3
```

> **获取方式**: [Kimi 开放平台](https://platform.moonshot.cn/) → API Key 管理

### 2. 构建并运行

```bash
# 编译运行
mvn spring-boot:run

# 或先打包再运行
mvn clean package
java -jar target/cashflow-agent-1.0.0.jar
```

### 3. 访问 Web 界面

打开浏览器: http://localhost:8080

## 📋 核心特性

### ✅ ReAct Agent 模式
- **Thought**: Agent 理解父 Skill，规划4步执行流程
- **Action**: 严格按顺序调用4个 Function Tool
- **Observation**: 每步结果实时反馈
- **分支判断**: 步骤2无异常时自动结束

### ✅ Flux&lt;ServerSentEvent&gt; 流式输出
```java
@PostMapping(value = "/analyze", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
public Flux<ServerSentEvent<AgentEvent>> analyze(@RequestBody AnalysisRequest request) {
    return reactAgentService.analyze(request);
}
```

### ✅ 父子 Skill 架构
- **父 Skill**: `CashflowAnalysisSkill.md` - 定义4步分析流程
- **原子 Skill**: 4个 Function Bean - 可独立复用

## 📁 项目结构

```
cashflow-agent/
├── pom.xml                                      # Maven 配置
├── src/
│   ├── main/
│   │   ├── java/com/example/cashflow/agent/
│   │   │   ├── CashflowAgentApplication.java
│   │   │   ├── config/
│   │   │   │   └── AgentConfig.java             # Function Bean 注册
│   │   │   ├── controller/
│   │   │   │   └── AnalysisController.java      # Flux SSE 接口
│   │   │   ├── dto/
│   │   │   │   ├── AgentEvent.java              # SSE 事件数据
│   │   │   │   ├── AnalysisRequest.java
│   │   │   │   ├── CashflowAccount.java
│   │   │   │   ├── ScenarioSummary.java
│   │   │   │   └── TransactionDetail.java
│   │   │   ├── service/
│   │   │   │   └── ReactAgentService.java       # ⭐ ReAct Agent 实现
│   │   │   └── tool/
│   │   │       └── CashflowAnalysisTools.java   # 4个原子 Tool
│   │   └── resources/
│   │       ├── application.properties
│   │       ├── static/
│   │       │   └── index.html                   # Flux SSE 前端
│   │       └── skills/
│   │           ├── CashflowAnalysisSkill.md     # ⭐ 父 Skill
│   │           └── ...
```

## 🔌 API 接口

### Flux SSE 分析接口

**POST** `/api/analyze` (Content-Type: text/event-stream)

**请求体：**
```json
{
  "companyCode": "COMPANY_A",
  "analysisMonth": "2024-03",
  "hierarchyLevel": "合并层级",
  "fluctuationThreshold": 20
}
```

**SSE 事件流：**

```
event: START
data: {"eventType":"START","message":"开始现金流波动率分析",...}

event: THINKING
data: {"eventType":"THINKING","message":"Agent 读取父 Skill",...}

event: STEP_START
data: {"eventType":"STEP_START","stepNumber":1,"stepName":"查询现金流科目数据",...}

event: STEP_COMPLETE
data: {"eventType":"STEP_COMPLETE","stepNumber":1,"output":"[...]",...}

event: THINKING
data: {"eventType":"THINKING","message":"步骤2: 检查各科目波动率...",...}

event: STEP_START
data: {"eventType":"STEP_START","stepNumber":2,...}

...

event: COMPLETE
data: {"eventType":"COMPLETE","message":"分析完成","output":"📋 现金流波动率分析完成..."}
```

## 🔄 ReAct 执行流程时序图

```
前端                    Controller              ReactAgentService              Tools
 |                         |                           |                        |
 |── POST /api/analyze ───>|                           |                        |
 |                         |── Flux<ServerSentEvent> ─>|                        |
 |                         |                           |                        |
 |<── event: START ────────|                           |                        |
 |                         |                           |── emit: START          |
 |                         |                           |                        |
 |<── event: THINKING ─────|                           |── Thought("步骤1...")  |
 |                         |                           |                        |
 |<── event: STEP_START ───|                           |── emit: STEP_START     |
 |                         |                           |── queryAccounts() ────>|
 |                         |                           |<── 返回科目数据 ───────|
 |<── event: STEP_COMPLETE─|                           |── emit: STEP_COMPLETE  |
 |                         |                           |                        |
 |<── event: THINKING ─────|                           |── Thought("步骤2...")  |
 |                         |                           |── checkFluctuation()──>|
 |                         |                           |<── 返回异常科目 ───────|
 |                         |                           |                        |
 |            ... (步骤3,4) ...                                                 |
 |                         |                           |                        |
 |<── event: COMPLETE ─────|                           |── emit: COMPLETE       |
 |                         |                           |                        |
 |<── 流结束 ──────────────|                           |                        |
```

## 🛠️ Skill 详解

### 父 Skill - CashflowAnalysisSkill.md

定义4步分析流程和分支逻辑：

```markdown
## 执行流程
1. queryCashflowAccounts - 查询3个核心科目
2. checkFluctuationRate - 检查波动率（阈值20%）
   - 无异常 → 结束
3. queryTransactionDetails - 获取明细（剔除关联交易）
4. classifyAndSummarize - 场景分类汇总
```

### 4个原子 Tool

```java
// 步骤1: 查询现金流科目
Function<QueryAccountsRequest, String> queryCashflowAccounts

// 步骤2: 检查波动率  
Function<CheckFluctuationRequest, String> checkFluctuationRate

// 步骤3: 获取交易明细
Function<QueryDetailsRequest, String> queryTransactionDetails

// 步骤4: 场景分类汇总
Function<ClassifyRequest, String> classifyAndSummarize
```

## ⚙️ 配置参数

| 配置项 | 说明 | 默认值 |
|--------|------|--------|
| `spring.ai.openai.api-key` | Kimi API Key | 必填 |
| `spring.ai.openai.base-url` | API 地址 | https://api.moonshot.cn |
| `spring.ai.openai.chat.options.model` | 模型 | kimi-k2.5 |
| `spring.ai.openai.chat.options.temperature` | 温度 | 0.3 |

## 📝 技术栈

| 技术 | 版本/说明 |
|------|-----------|
| Spring Boot | 3.2.0 |
| Spring AI | 1.1.2 (OpenAI/Kimi) |
| Spring WebFlux | Flux SSE |
| ReAct 模式 | 手动实现 Thought-Action-Observation 循环 |
| 流式处理 | Project Reactor (Flux + Sinks) |

## 🔮 扩展建议

### 1. 接入真实数据源
修改 `CashflowAnalysisTools` 中的方法：
```java
public String queryCashflowAccountsInternal(QueryAccountsRequest request) {
    // 调用财务系统 API
    List<CashflowAccount> accounts = financialApi.queryAccounts(...);
    return objectMapper.writeValueAsString(accounts);
}
```

### 2. 添加 LLM 智能结论
在步骤4后使用 LLM 生成自然语言分析：
```java
String aiConclusion = chatClient.prompt()
    .user("基于以下数据生成分析结论: " + summaryResult)
    .call()
    .content();
```

### 3. 支持更多分析场景
编写新的父 Skill，复用现有原子 Tool：
```markdown
# Skill: 利润波动分析
## 执行流程
1. queryProfitAccounts (复用查询工具)
2. checkProfitFluctuation (复用检查工具)
...
```

## 📄 License

MIT License
