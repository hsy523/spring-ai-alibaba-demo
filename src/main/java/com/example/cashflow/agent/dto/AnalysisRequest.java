package com.example.cashflow.agent.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 分析请求
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisRequest {
    
    /**
     * 分析月份 (格式: yyyy-MM)
     */
    private String analysisMonth;
    
    /**
     * 公司编码
     */
    private String companyCode;
    
    /**
     * 公司层级 (合并层级)
     */
    private String hierarchyLevel;
    
    /**
     * 需要分析的科目编码列表 (可选，不传则分析所有)
     */
    private List<String> accountCodes;
    
    /**
     * 波动率阈值 (默认 20%)
     */
    private Double fluctuationThreshold;
}
