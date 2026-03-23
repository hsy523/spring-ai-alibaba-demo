# Tool: ClassifyAndSummarizeTool

## 功能描述
对交易明细数据按交易场景进行分类汇总，计算各个场景本月与上月的金额和波动率，
识别导致科目波动的主要业务场景，为财务分析提供归因依据。

## 输入参数

| 参数名 | 类型 | 必填 | 描述 |
|--------|------|------|------|
| analysisMonth | String | 是 | 分析月份，格式 yyyy-MM |
| details | List<TransactionDetail> | 是 | 交易明细列表 |

## 输出结果

返回 `StepResult`，其中 resultData 为 `List<ScenarioSummary>`，按波动率绝对值降序排列。

### ScenarioSummary 对象结构

| 字段 | 类型 | 描述 |
|------|------|------|
| scenarioName | String | 场景分类名称 |
| currentMonthAmount | BigDecimal | 本月累计金额 |
| lastMonthAmount | BigDecimal | 上月累计金额 |
| fluctuationAmount | BigDecimal | 波动金额（本月-上月） |
| fluctuationRate | BigDecimal | 波动率（%），保留2位小数 |
| transactionCount | Integer | 该场景下的交易笔数 |

## 计算逻辑

### 分组统计
```java
Map<String, List<TransactionDetail>> scenarioGroups = details.stream()
    .collect(Collectors.groupingBy(TransactionDetail::getScenario));
```

### 波动率计算
```java
fluctuationRate = (currentMonth - lastMonth) / |lastMonth| * 100%
```

## 使用场景
这是分析流程的第四步，也是最后一步。通过对明细数据的场景化分析，
帮助财务人员快速定位导致现金流波动的具体业务原因。

## 输出示例

```
📈 场景分类汇总分析结果:
═══════════════════════════════════════

1. 客户回款
   本月: 1,250,000.00 | 上月: 980,000.00 | 波动: 270,000.00 | 波动率: 27.55% | 笔数: 15

2. 供应商付款
   本月: -850,000.00 | 上月: -620,000.00 | 波动: -230,000.00 | 波动率: -37.10% | 笔数: 12
   ⚠️ 重点关注：该场景波动显著
```

## 使用示例

```java
List<TransactionDetail> details = ...;
StepResult result = classifyAndSummarizeTool.execute("2024-03", details);

List<ScenarioSummary> summaries = (List<ScenarioSummary>) result.getResultData();

// 获取主要波动来源
ScenarioSummary topScenario = summaries.get(0);
System.out.println("主要波动来源: " + topScenario.getScenarioName());
```

## 注意事项
1. 结果按波动率绝对值降序排列，便于快速识别主要影响因素
2. 波动率超过 30% 的场景会被标记为"重点关注"
3. 分析结论会自动生成，包括主要波动来源和增减场景统计
4. 该步骤为分析流程终点，continueNext 固定为 false
