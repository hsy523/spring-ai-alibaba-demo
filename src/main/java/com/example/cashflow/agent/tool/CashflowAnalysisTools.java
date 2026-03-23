package com.example.cashflow.agent.tool;

import com.example.cashflow.agent.dto.CashflowAccount;
import com.example.cashflow.agent.dto.ScenarioSummary;
import com.example.cashflow.agent.dto.TransactionDetail;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 现金流分析工具类
 * 包含4个原子工具，供 Agent 调用
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CashflowAnalysisTools {

    private final ObjectMapper objectMapper;
    private final Random random = new Random(42);
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM");

    private static final String[] SCENARIOS = {
        "客户回款", "供应商付款", "工资发放", "税费缴纳", "银行手续费",
        "投资收益", "资产处置", "借款回收", "股东分红", "融资借款",
        "设备采购", "研发支出", "营销费用", "租金支付", "咨询服务"
    };

    private static final String[] COUNTERPARTIES = {
        "客户A", "客户B", "供应商X", "供应商Y", "员工", "税务局", "银行",
        "关联公司B", "关联公司C", "子公司D", "投资方E", "投资机构F"
    };

    // ==================== Request/Response 记录定义 ====================

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class QueryAccountsRequest {
        private String companyCode;
        private String analysisMonth;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CheckFluctuationRequest {
        private String companyCode;
        private String accountsJson;
        private Integer threshold;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class QueryDetailsRequest {
        private String companyCode;
        private String analysisMonth;
        private String accountsJson;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ClassifyRequest {
        private String analysisMonth;
        private String detailsJson;
    }

    // ==================== 工具方法实现 ====================

    /**
     * 步骤1: 查询现金流科目数据
     */
    public String queryCashflowAccountsInternal(QueryAccountsRequest request) {
        log.info("[Tool-步骤1] 查询现金流科目数据 - 公司:{}, 月份:{}", 
                request.getCompanyCode(), request.getAnalysisMonth());
        
        try {
            List<CashflowAccount> accounts = new ArrayList<>();
            accounts.add(generateAccount("ACCT001", "经营活动产生的现金流量", 1000000));
            accounts.add(generateAccount("ACCT002", "投资活动产生的现金流量", 500000));
            accounts.add(generateAccount("ACCT003", "筹资活动产生的现金流量", 300000));
            
            return objectMapper.writeValueAsString(accounts);
        } catch (JsonProcessingException e) {
            return "{\"error\":\"" + e.getMessage() + "\"}";
        }
    }

    /**
     * 步骤2: 检查波动率并筛选异常科目
     */
    public String checkFluctuationRateInternal(CheckFluctuationRequest request) {
        log.info("[Tool-步骤2] 检查波动率 - 公司:{}, 阈值:{}", 
                request.getCompanyCode(), request.getThreshold());
        
        try {
            List<CashflowAccount> accounts = objectMapper.readValue(
                    request.getAccountsJson(),
                    objectMapper.getTypeFactory().constructCollectionType(List.class, CashflowAccount.class)
            );
            
            BigDecimal thresholdBD = BigDecimal.valueOf(request.getThreshold() != null ? request.getThreshold() : 20);
            
            List<CashflowAccount> highFluctuationAccounts = accounts.stream()
                    .filter(account -> account.getFluctuationRate().abs().compareTo(thresholdBD) > 0)
                    .collect(Collectors.toList());
            
            return objectMapper.writeValueAsString(highFluctuationAccounts);
        } catch (JsonProcessingException e) {
            return "{\"error\":\"" + e.getMessage() + "\"}";
        }
    }

    /**
     * 步骤3: 获取交易明细数据
     */
    public String queryTransactionDetailsInternal(QueryDetailsRequest request) {
        log.info("[Tool-步骤3] 获取交易明细 - 公司:{}, 月份:{}", 
                request.getCompanyCode(), request.getAnalysisMonth());
        
        try {
            List<CashflowAccount> accounts = objectMapper.readValue(
                    request.getAccountsJson(),
                    objectMapper.getTypeFactory().constructCollectionType(List.class, CashflowAccount.class)
            );
            
            YearMonth currentMonth = YearMonth.parse(request.getAnalysisMonth(), formatter);
            YearMonth lastMonth = currentMonth.minusMonths(1);
            
            List<TransactionDetail> allDetails = new ArrayList<>();
            
            for (CashflowAccount account : accounts) {
                List<TransactionDetail> currentMonthDetails = generateTransactionDetails(
                        request.getCompanyCode(), account, currentMonth, 10 + random.nextInt(10));
                List<TransactionDetail> lastMonthDetails = generateTransactionDetails(
                        request.getCompanyCode(), account, lastMonth, 10 + random.nextInt(10));
                
                allDetails.addAll(currentMonthDetails);
                allDetails.addAll(lastMonthDetails);
            }
            
            List<TransactionDetail> filteredDetails = allDetails.stream()
                    .filter(detail -> !detail.getIsRelatedTransaction())
                    .collect(Collectors.toList());
            
            return objectMapper.writeValueAsString(filteredDetails);
        } catch (JsonProcessingException e) {
            return "{\"error\":\"" + e.getMessage() + "\"}";
        }
    }

    /**
     * 步骤4: 场景分类汇总分析
     */
    public String classifyAndSummarizeInternal(ClassifyRequest request) {
        log.info("[Tool-步骤4] 场景分类汇总 - 月份:{}", request.getAnalysisMonth());
        
        try {
            List<TransactionDetail> details = objectMapper.readValue(
                    request.getDetailsJson(),
                    objectMapper.getTypeFactory().constructCollectionType(List.class, TransactionDetail.class)
            );
            
            YearMonth currentMonth = YearMonth.parse(request.getAnalysisMonth(), formatter);
            YearMonth lastMonth = currentMonth.minusMonths(1);
            
            Map<String, List<TransactionDetail>> scenarioGroups = details.stream()
                    .collect(Collectors.groupingBy(TransactionDetail::getScenario));
            
            List<ScenarioSummary> summaries = new ArrayList<>();
            
            for (Map.Entry<String, List<TransactionDetail>> entry : scenarioGroups.entrySet()) {
                String scenario = entry.getKey();
                List<TransactionDetail> scenarioTransactions = entry.getValue();
                
                BigDecimal currentMonthAmount = scenarioTransactions.stream()
                        .filter(t -> YearMonth.from(t.getTransactionDate()).equals(currentMonth))
                        .map(TransactionDetail::getAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                
                BigDecimal lastMonthAmount = scenarioTransactions.stream()
                        .filter(t -> YearMonth.from(t.getTransactionDate()).equals(lastMonth))
                        .map(TransactionDetail::getAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                
                BigDecimal fluctuationAmount = currentMonthAmount.subtract(lastMonthAmount);
                BigDecimal fluctuationRate = calculateFluctuationRate(currentMonthAmount, lastMonthAmount);
                
                summaries.add(ScenarioSummary.builder()
                        .scenarioName(scenario)
                        .currentMonthAmount(currentMonthAmount)
                        .lastMonthAmount(lastMonthAmount)
                        .fluctuationAmount(fluctuationAmount)
                        .fluctuationRate(fluctuationRate)
                        .transactionCount(scenarioTransactions.size())
                        .build());
            }
            
            summaries.sort(Comparator.comparing(ScenarioSummary::getFluctuationRate,
                    Comparator.comparing(BigDecimal::abs)).reversed());
            
            return objectMapper.writeValueAsString(summaries);
        } catch (JsonProcessingException e) {
            return "{\"error\":\"" + e.getMessage() + "\"}";
        }
    }

    // ==================== 辅助方法 ====================

    private CashflowAccount generateAccount(String code, String name, double baseAmount) {
        BigDecimal lastMonth = BigDecimal.valueOf(baseAmount * (0.9 + random.nextDouble() * 0.2));
        lastMonth = lastMonth.setScale(2, RoundingMode.HALF_UP);
        
        double fluctuation = -0.3 + random.nextDouble() * 0.8;
        BigDecimal currentMonth = lastMonth.multiply(BigDecimal.valueOf(1 + fluctuation));
        currentMonth = currentMonth.setScale(2, RoundingMode.HALF_UP);
        
        BigDecimal diffAmount = currentMonth.subtract(lastMonth);
        BigDecimal fluctuationRate = diffAmount.divide(lastMonth.abs(), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);
        
        boolean needDetail = fluctuationRate.abs().compareTo(BigDecimal.valueOf(20)) > 0;
        
        return CashflowAccount.builder()
                .accountCode(code)
                .accountName(name)
                .currentMonthAmount(currentMonth)
                .lastMonthAmount(lastMonth)
                .fluctuationAmount(diffAmount)
                .fluctuationRate(fluctuationRate)
                .needDetailAnalysis(needDetail)
                .build();
    }

    private List<TransactionDetail> generateTransactionDetails(String companyCode,
                                                               CashflowAccount account,
                                                               YearMonth month,
                                                               int count) {
        List<TransactionDetail> details = new ArrayList<>();
        
        for (int i = 0; i < count; i++) {
            int dayOfMonth = 1 + random.nextInt(month.lengthOfMonth());
            LocalDate transactionDate = month.atDay(dayOfMonth);
            
            String scenario = SCENARIOS[random.nextInt(SCENARIOS.length)];
            String counterparty = COUNTERPARTIES[random.nextInt(COUNTERPARTIES.length)];
            boolean isRelated = counterparty.contains("关联") || counterparty.contains("子公司");
            BigDecimal amount = generateAmount(account.getAccountCode(), scenario);
            
            details.add(TransactionDetail.builder()
                    .transactionId(String.format("TXN%s%s%05d",
                            companyCode, month.format(formatter), i))
                    .transactionDate(transactionDate)
                    .accountCode(account.getAccountCode())
                    .accountName(account.getAccountName())
                    .amount(amount)
                    .scenario(scenario)
                    .counterparty(counterparty)
                    .isRelatedTransaction(isRelated)
                    .remark(isRelated ? "合并范围内关联交易" : "正常业务交易")
                    .build());
        }
        
        return details;
    }

    private BigDecimal generateAmount(String accountCode, String scenario) {
        double baseAmount = 10000 + random.nextDouble() * 90000;
        
        switch (accountCode) {
            case "ACCT001":
                baseAmount *= 1.5;
                break;
            case "ACCT002":
                baseAmount *= 3.0;
                break;
            case "ACCT003":
                baseAmount *= 5.0;
                break;
        }
        
        if (scenario.equals("银行手续费")) {
            baseAmount = 50 + random.nextDouble() * 450;
        }
        
        if (random.nextBoolean()) {
            baseAmount = -baseAmount;
        }
        
        return BigDecimal.valueOf(baseAmount).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateFluctuationRate(BigDecimal current, BigDecimal last) {
        if (last.compareTo(BigDecimal.ZERO) == 0) {
            return current.compareTo(BigDecimal.ZERO) > 0
                    ? BigDecimal.valueOf(100)
                    : BigDecimal.ZERO;
        }
        
        return current.subtract(last)
                .divide(last.abs(), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);
    }
}
