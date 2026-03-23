# Skill: CashflowAnalysisSkill（现金流波动率分析）

## 技能描述

本 Skill 用于对财务报表中的现金流科目进行波动率分析，通过多步骤协作识别异常波动的科目，
并深入分析导致波动的具体业务场景。适用于财务分析、审计检查、经营分析等场景。

## 执行流程（必须严格按顺序执行）

```
开始分析
    ↓
步骤1: 查询现金流科目数据 (queryCashflowAccounts)
    ↓
步骤2: 检查波动率并筛选异常科目 (checkFluctuationRate)
    ↓
    ├─ 如果没有异常科目 → 结束分析，输出"所有科目正常"
    ↓
步骤3: 获取交易明细数据 (queryTransactionDetails)
    ↓
步骤4: 场景分类汇总分析 (classifyAndSummarize)
    ↓
结束分析，输出结论
```

## 输入参数

| 参数名 | 类型 | 必填 | 描述 |
|--------|------|------|------|
| companyCode | String | 是 | 公司编码，如 "COMPANY_A" |
| analysisMonth | String | 是 | 分析月份，格式 yyyy-MM，如 "2024-03" |
| fluctuationThreshold | Double | 否 | 波动率阈值，默认 20% |

## 执行步骤详解

### 步骤1: 查询现金流科目数据

**目的**: 获取指定公司的现金流流量表核心科目数据

**调用工具**: `queryCashflowAccounts`

**输入**:
- companyCode: 公司编码
- analysisMonth: 分析月份

**输出**: 
- List<CashflowAccount> 包含3个科目：
  - ACCT001: 经营活动产生的现金流量
  - ACCT002: 投资活动产生的现金流量
  - ACCT003: 筹资活动产生的现金流量

**每个科目包含**:
- accountCode: 科目编码
- accountName: 科目名称
- currentMonthAmount: 本月金额
- lastMonthAmount: 上月金额
- fluctuationRate: 波动率(%)
- needDetailAnalysis: 是否需要明细分析（波动率绝对值>阈值）

---

### 步骤2: 检查波动率并筛选异常科目

**目的**: 判断哪些科目需要进一步明细分析

**调用工具**: `checkFluctuationRate`

**输入**:
- companyCode: 公司编码
- accounts: 步骤1获取的科目列表

**处理逻辑**:
1. 遍历所有科目
2. 检查每个科目的 fluctuationRate 绝对值是否大于阈值(默认20%)
3. 筛选出 needDetailAnalysis=true 的科目

**分支判断**:
- **如果筛选结果为空**: 
  - 输出"所有现金流科目波动正常，无需进一步分析"
  - 结束整个分析流程
  
- **如果有异常科目**:
  - 记录需要分析的科目列表
  - 继续执行步骤3

---

### 步骤3: 获取交易明细数据

**目的**: 针对异常科目获取详细的交易流水，并剔除关联交易

**调用工具**: `queryTransactionDetails`

**输入**:
- companyCode: 公司编码
- analysisMonth: 分析月份
- accounts: 步骤2筛选出的异常科目列表

**处理逻辑**:
1. 针对每个异常科目，获取本月和上月的交易明细
2. 识别并标记关联交易（交易对手方包含"关联"、"子公司"等）
3. 剔除关联交易，保留真实外部交易

**输出**:
- List<TransactionDetail> 过滤后的交易明细

**每个明细包含**:
- transactionId: 交易流水号
- transactionDate: 交易日期
- accountCode: 所属科目
- amount: 交易金额
- scenario: 交易场景（如"客户回款"、"供应商付款"）
- counterparty: 交易对手方
- isRelatedTransaction: 是否关联交易

---

### 步骤4: 场景分类汇总分析

**目的**: 按业务场景对交易进行分类汇总，识别波动归因

**调用工具**: `classifyAndSummarize`

**输入**:
- analysisMonth: 分析月份
- details: 步骤3获取的交易明细列表

**处理逻辑**:
1. 按 scenario 字段对交易明细进行分组
2. 对每个场景计算：
   - 本月累计金额
   - 上月累计金额
   - 波动金额（本月-上月）
   - 波动率(%)
   - 交易笔数
3. 按波动率绝对值降序排列

**输出**:
- List<ScenarioSummary> 场景汇总列表

**生成分析结论**:
- 主要波动来源（波动率最高的场景）
- 增长场景和下降场景的数量统计
- 各场景的详细波动数据

---

## 输出格式

### 执行过程输出（每步完成后输出）

```
[步骤{X}] {步骤名称}
状态: {RUNNING|COMPLETED|FAILED}
执行内容: {详细执行内容和结果}
```

### 最终结论输出

```
📋 现金流波动率分析完成
═══════════════════════════════════════

📊 场景分类汇总分析结果:

1. {场景名称}
   本月: {金额} | 上月: {金额} | 波动: {金额} | 波动率: {X}%

2. {场景名称}
   ...

分析结论:
   • 主要波动来源：{场景名}（波动率 X%）
   • 增长场景：X 个，下降场景：Y 个
```

## 注意事项

1. **必须严格按顺序执行**4个步骤，不能跳过或并行
2. **步骤2是分支点**，如果没有异常科目必须终止流程
3. **关联交易剔除**在步骤3中自动完成
4. **所有金额计算**保留2位小数
5. **波动率计算**: (本月-上月)/|上月| × 100%

## 与其他 Skill 的关系

本 Skill 组合使用了以下原子 Skill:
- QueryCashflowAccountTool - 查询科目数据
- CheckFluctuationRateTool - 波动率检查
- QueryTransactionDetailTool - 查询交易明细
- ClassifyAndSummarizeTool - 场景分类汇总

这些原子 Skill 可以被其他父 Skill 组合使用。
