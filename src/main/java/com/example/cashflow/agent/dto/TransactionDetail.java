package com.example.cashflow.agent.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 交易明细数据
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionDetail {
    
    /**
     * 交易流水号
     */
    private String transactionId;
    
    /**
     * 交易日期
     */
    private LocalDate transactionDate;
    
    /**
     * 科目编码
     */
    private String accountCode;
    
    /**
     * 科目名称
     */
    private String accountName;
    
    /**
     * 交易金额
     */
    private BigDecimal amount;
    
    /**
     * 交易场景/类型
     */
    private String scenario;
    
    /**
     * 交易对手方
     */
    private String counterparty;
    
    /**
     * 是否关联交易
     */
    private Boolean isRelatedTransaction;
    
    /**
     * 备注
     */
    private String remark;
}
