package com.example.cashflow.agent.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 现金流科目数据
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CashflowAccount {
    
    /**
     * 科目编码
     */
    private String accountCode;
    
    /**
     * 科目名称
     */
    private String accountName;
    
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
     * 是否需要明细分析 (波动率 > 20%)
     */
    private Boolean needDetailAnalysis;
}
