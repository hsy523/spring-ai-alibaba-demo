# Tool: QueryCashflowAccountTool

## 功能描述
查询指定公司的现金流流量表数据，获取3个核心科目（经营活动、投资活动、筹资活动现金流）的本月和上月金额，并计算波动率。

## 输入参数

| 参数名 | 类型 | 必填 | 描述 |
|--------|------|------|------|
| companyCode | String | 是 | 公司编码，如 "COMPANY_A" |
| analysisMonth | String | 是 | 分析月份，格式 yyyy-MM，如 "2024-03" |

## 输出结果

返回 `List<CashflowAccount>` 列表，每个对象包含：

| 字段 | 类型 | 描述 |
|------|------|------|
| accountCode | String | 科目编码，如 "ACCT001" |
| accountName | String | 科目名称 |
| currentMonthAmount | BigDecimal | 本月金额 |
| lastMonthAmount | BigDecimal | 上月金额 |
| fluctuationAmount | BigDecimal | 波动金额（本月-上月） |
| fluctuationRate | BigDecimal | 波动率（%），保留2位小数 |
| needDetailAnalysis | Boolean | 是否需要明细分析（波动率绝对值>20%为true） |

## 使用场景
这是分析流程的第一步，用于识别哪些现金流科目存在显著波动，为后续明细分析提供输入。

## 使用示例

```java
StepResult result = queryCashflowAccountTool.execute("COMPANY_A", "2024-03");
List<CashflowAccount> accounts = (List<CashflowAccount>) result.getResultData();

// 筛选需要明细分析的科目
List<CashflowAccount> needAnalysis = accounts.stream()
    .filter(CashflowAccount::getNeedDetailAnalysis)
    .collect(Collectors.toList());
```

## 注意事项
1. 当前使用模拟数据生成，实际场景应替换为真实数据库查询
2. 波动率阈值默认为 20%，可通过参数调整
3. 返回的科目固定为3个：经营活动、投资活动、筹资活动现金流
