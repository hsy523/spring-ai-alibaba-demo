package com.example.cashflow.agent.controller;

import com.example.cashflow.agent.dto.AgentEvent;
import com.example.cashflow.agent.dto.AnalysisRequest;
import com.example.cashflow.agent.service.CashflowAnalysisAgentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.Map;

/**
 * 分析控制器
 * 
 * 提供 Flux<ServerSentEvent> 流式接口，使用 ReActAgent 执行分析
 */
@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AnalysisController {

    private final CashflowAnalysisAgentService agentService;

    /**
     * 执行现金流分析（ReActAgent + Flux<ServerSentEvent> 流式输出）
     * 
     * ReActAgent 自主判断执行步骤：
     * 1. 读取父 Skill 理解分析流程
     * 2. 自主决定调用哪个 Tool
     * 3. 根据 Tool 结果决定下一步行动
     * 4. 直到完成分析
     */
    @PostMapping(value = "/analyze", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<AgentEvent>> analyze(@RequestBody AnalysisRequest request) {
        log.info("[Controller] 收到分析请求: 公司={}, 月份={}", 
                request.getCompanyCode(), request.getAnalysisMonth());

        // 参数校验
        String error = validateRequest(request);
        if (error != null) {
            return Flux.just(ServerSentEvent.<AgentEvent>builder()
                    .event("ERROR")
                    .data(AgentEvent.builder()
                            .eventType("ERROR")
                            .message(error)
                            .build())
                    .build());
        }

        // 使用 ReActAgent 执行分析
        return agentService.analyze(request);
    }

    /**
     * 健康检查
     */
    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of(
                "status", "UP",
                "service", "cashflow-analysis-agent",
                "type", "react-agent-with-skills",
                "version", "1.0.0"
        );
    }

    /**
     * 获取示例请求
     */
    @GetMapping("/sample-request")
    public AnalysisRequest getSampleRequest() {
        return AnalysisRequest.builder()
                .companyCode("COMPANY_A")
                .analysisMonth("2024-03")
                .hierarchyLevel("合并层级")
                .fluctuationThreshold(20.0)
                .build();
    }

    /**
     * 请求参数校验
     */
    private String validateRequest(AnalysisRequest request) {
        if (request.getCompanyCode() == null || request.getCompanyCode().trim().isEmpty()) {
            return "公司编码不能为空";
        }
        if (request.getAnalysisMonth() == null || !request.getAnalysisMonth().matches("\\d{4}-\\d{2}")) {
            return "分析月份格式应为 yyyy-MM";
        }
        return null;
    }
}
