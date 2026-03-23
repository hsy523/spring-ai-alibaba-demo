package com.example.cashflow.agent.service;

import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.agent.hook.skills.SkillsAgentHook;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import com.alibaba.cloud.ai.graph.skills.registry.SkillRegistry;
import com.alibaba.cloud.ai.graph.skills.registry.classpath.ClasspathSkillRegistry;
import com.example.cashflow.agent.dto.AgentEvent;
import com.example.cashflow.agent.dto.AnalysisRequest;
import com.example.cashflow.agent.tool.CashflowAnalysisTools;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.core.io.ResourceLoader;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;
import reactor.core.scheduler.Schedulers;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 现金流分析 Agent 服务
 * 
 * 使用 Spring AI Alibaba ReactAgent + Skills 实现
 * Agent 自主判断执行步骤，通过 SkillsAgentHook 注入父 Skill
 */
@Slf4j
@Service
public class CashflowAnalysisAgentService {

    private final ChatModel chatModel;
    private final ResourceLoader resourceLoader;
    private final ObjectMapper objectMapper;
    private final CashflowAnalysisTools tools;

    public CashflowAnalysisAgentService(ChatModel chatModel, 
                                       ResourceLoader resourceLoader,
                                       ObjectMapper objectMapper,
                                       CashflowAnalysisTools tools) {
        this.chatModel = chatModel;
        this.resourceLoader = resourceLoader;
        this.objectMapper = objectMapper;
        this.tools = tools;
    }

    /**
     * 执行现金流分析
     * 
     * 使用 ReactAgent 自主判断执行步骤
     */
    public Flux<ServerSentEvent<AgentEvent>> analyze(AnalysisRequest request) {
        String requestId = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        log.info("[ReActAgent] 开始分析 - RequestID: {}, 公司: {}", requestId, request.getCompanyCode());

        Sinks.Many<ServerSentEvent<AgentEvent>> sink = Sinks.many().multicast().onBackpressureBuffer();

        Schedulers.boundedElastic().schedule(() -> {
            try {
                executeWithAgent(request, requestId, sink);
            } catch (Exception e) {
                log.error("[ReActAgent] 执行异常", e);
                emitError(sink, requestId, e.getMessage());
                sink.tryEmitComplete();
            }
        });

        return sink.asFlux();
    }

    /**
     * 使用 ReactAgent 执行分析
     */
    private void executeWithAgent(AnalysisRequest request, String requestId, 
                                  Sinks.Many<ServerSentEvent<AgentEvent>> sink) throws Exception {
        
        // 1. 发送开始事件
        emitEvent(sink, buildEvent(requestId, "START", 0, "开始现金流波动率分析", 
                String.format("公司: %s, 月份: %s", request.getCompanyCode(), request.getAnalysisMonth()),
                null, null));

        // 2. 创建 SkillRegistry - 从 classpath 加载 skills
        SkillRegistry registry = ClasspathSkillRegistry.builder()
                .classpathPath("skills")
                .build();

        // 3. 创建 SkillsAgentHook - 注入技能列表和 read_skill 工具
        SkillsAgentHook skillsHook = SkillsAgentHook.builder()
                .skillRegistry(registry)
                .build();

        // 4. 创建 ToolCallbacks
        ToolCallback queryAccountsTool = FunctionToolCallback.builder(
                "queryCashflowAccounts",
                tools::queryCashflowAccountsInternal
            )
            .description("查询现金流科目数据，获取3个核心科目的本月和上月金额")
            .inputType(CashflowAnalysisTools.QueryAccountsRequest.class)
            .build();

        ToolCallback checkFluctuationTool = FunctionToolCallback.builder(
                "checkFluctuationRate",
                tools::checkFluctuationRateInternal
            )
            .description("检查波动率并筛选异常科目，返回波动率超过阈值的科目列表")
            .inputType(CashflowAnalysisTools.CheckFluctuationRequest.class)
            .build();

        ToolCallback queryDetailsTool = FunctionToolCallback.builder(
                "queryTransactionDetails",
                tools::queryTransactionDetailsInternal
            )
            .description("获取交易明细数据，自动剔除合并范围内的关联交易")
            .inputType(CashflowAnalysisTools.QueryDetailsRequest.class)
            .build();

        ToolCallback classifyTool = FunctionToolCallback.builder(
                "classifyAndSummarize",
                tools::classifyAndSummarizeInternal
            )
            .description("按场景分类汇总分析，计算各场景本月与上月的波动率")
            .inputType(CashflowAnalysisTools.ClassifyRequest.class)
            .build();

        // 5. 构建 ReactAgent
        ReactAgent agent = ReactAgent.builder()
                .name("cashflow-analysis-agent")
                .model(chatModel)
                .systemPrompt("你是一个专业的财务分析助手，擅长现金流波动率分析。" +
                        "你可以使用 CashflowAnalysisSkill 技能来指导分析流程。" +
                        "请根据技能说明自主决定调用哪个工具，按步骤完成分析。")
                .tools(List.of(queryAccountsTool, checkFluctuationTool, queryDetailsTool, classifyTool))
                .hooks(List.of(skillsHook))
                .saver(new MemorySaver())
                .build();

        emitEvent(sink, buildEvent(requestId, "THINKING", 0, 
                "ReActAgent 初始化完成", 
                "Agent 已加载 Skill 和 4 个 Tools，将自主判断执行步骤", 
                null, null));

        // 6. 构建用户输入
        String userInput = buildUserInput(request);

        // 7. 执行 Agent（流式输出）
        agent.stream(userInput)
                .subscribe(
                        chunk -> {
                            // 处理每个输出 chunk
                            processChunk(chunk, requestId, sink);
                        },
                        error -> {
                            log.error("[ReActAgent] 流式输出错误", error);
                            emitError(sink, requestId, "Agent 执行错误: " + error.getMessage());
                            sink.tryEmitComplete();
                        },
                        () -> {
                            // 执行完成
                            emitEvent(sink, buildEvent(requestId, "COMPLETE", 5, 
                                    "分析完成", "现金流波动率分析已完成", null, null));
                            sink.tryEmitComplete();
                            
                            log.info("[ReActAgent] 分析完成 - RequestID: {}", requestId);
                        }
                );
    }

    /**
     * 处理 Agent 输出 chunk
     */
    private void processChunk(Object chunk, String requestId, Sinks.Many<ServerSentEvent<AgentEvent>> sink) {
        if (chunk == null) return;
        
        try {
            String text = chunk.toString();
            String lowerText = text.toLowerCase();
            
            // 检测工具调用
            if (lowerText.contains("querycashflowaccounts") || lowerText.contains("查询现金流")) {
                emitEvent(sink, buildEvent(requestId, "STEP_START", 1, 
                        "Agent 调用 Tool: queryCashflowAccounts", text, null, null));
                        
            } else if (lowerText.contains("checkfluctuationrate") || lowerText.contains("检查波动率")) {
                emitEvent(sink, buildEvent(requestId, "STEP_START", 2, 
                        "Agent 调用 Tool: checkFluctuationRate", text, null, null));
                        
            } else if (lowerText.contains("querytransactiondetails") || lowerText.contains("获取交易明细")) {
                emitEvent(sink, buildEvent(requestId, "STEP_START", 3, 
                        "Agent 调用 Tool: queryTransactionDetails", text, null, null));
                        
            } else if (lowerText.contains("classifyandsummarize") || lowerText.contains("场景分类")) {
                emitEvent(sink, buildEvent(requestId, "STEP_START", 4, 
                        "Agent 调用 Tool: classifyAndSummarize", text, null, null));
                        
            } else if (lowerText.contains("read_skill") || lowerText.contains("读取技能")) {
                emitEvent(sink, buildEvent(requestId, "THINKING", 0, 
                        "Agent 读取 Skill", text, null, null));
                        
            } else {
                // 其他输出（思考过程等）
                emitEvent(sink, buildEvent(requestId, "THINKING", 0, 
                        "Agent 输出", text, null, null));
            }
            
        } catch (Exception e) {
            log.debug("处理 chunk 失败: {}", e.getMessage());
        }
    }

    /**
     * 构建用户输入
     */
    private String buildUserInput(AnalysisRequest request) {
        return String.format("""
            请执行现金流波动率分析：
            
            === 分析参数 ===
            - 公司编码: %s
            - 分析月份: %s
            - 公司层级: %s
            - 波动率阈值: %s%%
            
            === 执行要求 ===
            1. 首先使用 read_skill 工具读取 CashflowAnalysisSkill 技能文档
            2. 根据技能说明的4步流程，自主决定调用哪个工具
            3. 如果步骤2发现没有异常科目，直接输出结论结束
            4. 最后输出完整的分析结论
            
            请在执行过程中说明你的思考和决策过程。
            """,
            request.getCompanyCode(),
            request.getAnalysisMonth(),
            request.getHierarchyLevel() != null ? request.getHierarchyLevel() : "合并层级",
            request.getFluctuationThreshold() != null ? request.getFluctuationThreshold() : 20
        );
    }

    /**
     * 构建 AgentEvent
     */
    private AgentEvent buildEvent(String requestId, String eventType, int stepNumber, 
                                  String message, Object data, Object input, Object output) {
        return AgentEvent.builder()
                .requestId(requestId)
                .eventType(eventType)
                .stepNumber(stepNumber)
                .stepName(getStepName(stepNumber))
                .message(message)
                .data(data)
                .input(input)
                .output(output)
                .timestamp(LocalDateTime.now())
                .build();
    }

    /**
     * 发送事件
     */
    private void emitEvent(Sinks.Many<ServerSentEvent<AgentEvent>> sink, AgentEvent event) {
        ServerSentEvent<AgentEvent> sse = ServerSentEvent.<AgentEvent>builder()
                .id(event.getRequestId() + "-" + event.getStepNumber())
                .event(event.getEventType())
                .data(event)
                .build();
        
        Sinks.EmitResult result = sink.tryEmitNext(sse);
        if (result.isFailure()) {
            log.warn("发送 SSE 事件失败: {}", result);
        }
    }

    /**
     * 发送错误事件
     */
    private void emitError(Sinks.Many<ServerSentEvent<AgentEvent>> sink, String requestId, String errorMsg) {
        AgentEvent event = buildEvent(requestId, "ERROR", 0, errorMsg, null, null, null);
        ServerSentEvent<AgentEvent> sse = ServerSentEvent.<AgentEvent>builder()
                .id(requestId + "-error")
                .event("ERROR")
                .data(event)
                .build();
        sink.tryEmitNext(sse);
    }

    /**
     * 获取步骤名称
     */
    private String getStepName(int stepNumber) {
        return switch (stepNumber) {
            case 1 -> "查询现金流科目数据";
            case 2 -> "波动率检查与筛选";
            case 3 -> "获取交易明细数据";
            case 4 -> "场景分类汇总分析";
            case 5 -> "分析完成";
            default -> "Agent 思考";
        };
    }
}
