package com.example.cashflow.agent.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 场景分类汇总数据
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScenarioSummary {
    
    /**
     * 场景分类名称
     */
    private String scenarioName;
    
    /**
     * 本月金额
     */
    private BigDecimal currentMonthAmount;
    
    /**
     * 上月金额
     */
    private BigDecimal lastMonthAmount;
    
    /**
     * 波动金额
     */
    private BigDecimal fluctuationAmount;
    
    /**
     * 波动率 (%)
     */
    private BigDecimal fluctuationRate;
    
    /**
     * 交易笔数
     */
    private Integer transactionCount;
}
