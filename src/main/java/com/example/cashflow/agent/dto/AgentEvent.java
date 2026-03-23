package com.example.cashflow.agent.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Agent 流式事件
 * 用于 SSE 实时推送执行进展
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentEvent {
    
    /**
     * 请求ID
     */
    private String requestId;
    
    /**
     * 事件类型:
     * - START: 开始分析
     * - THINKING: Agent 思考中
     * - STEP_START: 步骤开始执行
     * - STEP_COMPLETE: 步骤执行完成
     * - COMPLETE: 分析完成
     * - ERROR: 发生错误
     */
    private String eventType;
    
    /**
     * 步骤序号 (1-4)
     */
    private Integer stepNumber;
    
    /**
     * 步骤名称
     */
    private String stepName;
    
    /**
     * 消息/描述
     */
    private String message;
    
    /**
     * 输入数据 (步骤开始时)
     */
    private Object input;
    
    /**
     * 输出数据 (步骤完成时)
     */
    private Object output;
    
    /**
     * 附加数据
     */
    private Object data;
    
    /**
     * 时间戳
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss.SSS")
    private LocalDateTime timestamp;
}
