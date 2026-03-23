# Tool: CheckFluctuationRateTool

## 功能描述
检查现金流科目的波动率，筛选出波动率绝对值大于20%的科目，作为下一步明细分析的目标。
如果没有超过阈值的科目，则终止分析流程。

## 输入参数

| 参数名 | 类型 | 必填 | 描述 |
|--------|------|------|------|
| companyCode | String | 是 | 公司编码 |
| accounts | List<CashflowAccount> | 是 | 上一步查询到的科目列表 |

## 输出结果

返回 `StepResult`，其中 resultData 为 `List<CashflowAccount>`，包含所有波动率超过阈值的科目。

### 判断逻辑
```
if |fluctuationRate| > 20% then
    needDetailAnalysis = true
    continueNext = true
else
    needDetailAnalysis = false
```

### 流程控制
- 如果有科目超过阈值：`continueNext = true`，继续执行下一步明细分析
- 如果无科目超过阈值：`continueNext = false`，分析流程结束

## 使用场景
这是分析流程的第二步，作为流程控制节点，决定是否需要进入明细数据分析阶段。

## 使用示例

```java
List<CashflowAccount> accounts = (List<CashflowAccount>) step1Result.getResultData();
StepResult result = checkFluctuationRateTool.execute("COMPANY_A", accounts);

if (result.getContinueNext()) {
    List<CashflowAccount> needAnalysis = (List<CashflowAccount>) result.getResultData();
    // 继续下一步...
} else {
    // 分析结束，所有科目正常
}
```

## 注意事项
1. 阈值固定为 20%，如需调整可修改源码或使用配置
2. 结果列表中的科目已按波动率绝对值降序排列
3. 负向波动（减少）和正向波动（增加）都会触发明细分析
