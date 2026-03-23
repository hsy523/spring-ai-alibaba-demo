package com.example.cashflow.agent;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 现金流分析 Agent 应用启动类
 * 
 * @author AI Assistant
 */
@SpringBootApplication
public class CashflowAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(CashflowAgentApplication.class, args);
        System.out.println("╔════════════════════════════════════════════════════════════╗");
        System.out.println("║          现金流波动率分析 Agent 启动成功！                  ║");
        System.out.println("║  访问地址: http://localhost:8080                           ║");
        System.out.println("╚════════════════════════════════════════════════════════════╝");
    }
}
