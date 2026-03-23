# Tool: QueryTransactionDetailTool

## 功能描述
针对波动率超过阈值的现金流科目，获取指定公司在该科目下的交易明细数据，
并自动剔除合并范围内的关联交易数据，保留真实的外部交易用于分析。

## 输入参数

| 参数名 | 类型 | 必填 | 描述 |
|--------|------|------|------|
| companyCode | String | 是 | 公司编码 |
| analysisMonth | String | 是 | 分析月份，格式 yyyy-MM |
| accounts | List<CashflowAccount> | 是 | 需要分析的科目列表 |

## 输出结果

返回 `StepResult`，其中 resultData 为 `List<TransactionDetail>`，包含过滤后的有效交易明细。

### TransactionDetail 对象结构

| 字段 | 类型 | 描述 |
|------|------|------|
| transactionId | String | 交易流水号 |
| transactionDate | LocalDate | 交易日期 |
| accountCode | String | 所属科目编码 |
| accountName | String | 所属科目名称 |
| amount | BigDecimal | 交易金额（正数流入，负数流出） |
| scenario | String | 交易场景/业务类型 |
| counterparty | String | 交易对手方 |
| isRelatedTransaction | Boolean | 是否关联交易 |
| remark | String | 备注说明 |

### 关联交易判定规则
当前模拟实现中，以下关键词判定为关联交易：
- 包含"关联"字样
- 包含"子公司"字样

实际应用中应根据企业组织架构配置判断逻辑。

## 使用场景
这是分析流程的第三步，针对异常波动的科目，深入获取明细数据，
为后续场景分类和波动归因提供数据基础。

## 使用示例

```java
List<CashflowAccount> highFluctuationAccounts = ...;
StepResult result = queryTransactionDetailTool.execute(
    "COMPANY_A", "2024-03", highFluctuationAccounts);

List<TransactionDetail> details = (List<TransactionDetail>) result.getResultData();

// 按场景分组
Map<String, List<TransactionDetail>> byScenario = details.stream()
    .collect(Collectors.groupingBy(TransactionDetail::getScenario));
```

## 注意事项
1. 自动剔除关联交易，避免合并报表内部抵消影响分析
2. 生成数据时会同时包含本月和上月的数据用于对比
3. 交易场景和对手方为预定义枚举，实际应用应从配置表读取
4. 金额随机生成但会根据科目类型调整规模
