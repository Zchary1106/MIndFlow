package com.enterprise.knowledge.agent.tool;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

/**
 * 计算器工具
 * 支持数学表达式计算和常用数学函数
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
public class CalculatorTool implements Tool {

    @Override
    public String getName() {
        return "calculator";
    }

    @Override
    public String getDescription() {
        return "数学计算工具，支持四则运算、括号、幂运算、常用数学函数(sqrt, sin, cos, tan, log, abs)等";
    }

    @Override
    public List<ToolParameter> getParameters() {
        return List.of(
            ToolParameter.builder()
                .name("expression")
                .type("string")
                .description("数学表达式，如: 2+3*4, (10+5)/3, sqrt(16), sin(3.14159/2)")
                .required(true)
                .build(),
            ToolParameter.builder()
                .name("precision")
                .type("number")
                .description("小数精度，默认 6 位")
                .required(false)
                .defaultValue(6)
                .build()
        );
    }

    @Override
    public ToolResult execute(Map<String, Object> params) {
        try {
            String expression = (String) params.get("expression");
            int precision = ((Number) params.getOrDefault("precision", 6)).intValue();

            if (expression == null || expression.trim().isEmpty()) {
                return ToolResult.failure("表达式不能为空");
            }

            log.info("Calculating expression: {}", expression);

            // 安全检查
            if (!isValidExpression(expression)) {
                return ToolResult.failure("不安全的表达式，只允许数学运算");
            }

            // 预处理表达式 (替换数学函数为 Java 格式)
            String processedExpr = preprocessExpression(expression);

            // 计算
            double result = evaluateExpression(processedExpr);

            // 格式化结果
            BigDecimal bd = BigDecimal.valueOf(result).setScale(precision, RoundingMode.HALF_UP);
            String formattedResult = bd.stripTrailingZeros().toPlainString();

            return ToolResult.builder()
                    .success(true)
                    .data(Map.of(
                        "expression", expression,
                        "result", result,
                        "formattedResult", formattedResult
                    ))
                    .message(String.format("%s = %s", expression, formattedResult))
                    .build();

        } catch (ArithmeticException e) {
            return ToolResult.failure("计算错误: " + e.getMessage());
        } catch (Exception e) {
            log.error("Calculation failed: {}", e.getMessage());
            return ToolResult.failure("表达式无效: " + e.getMessage());
        }
    }

    @Override
    public String getExample() {
        return "计算 (100 + 50) * 2 / 3";
    }

    /**
     * 验证表达式是否安全
     */
    private boolean isValidExpression(String expression) {
        // 只允许数字、运算符、括号和数学函数名
        String sanitized = expression.toLowerCase()
                .replaceAll("[0-9.+\\-*/^()%\\s]", "")
                .replaceAll("sqrt|sin|cos|tan|log|ln|abs|pow|exp|floor|ceil|round|pi|e", "");
        
        return sanitized.isEmpty();
    }

    /**
     * 预处理表达式
     */
    private String preprocessExpression(String expression) {
        return expression
                .replaceAll("(?i)sqrt\\(", "Math.sqrt(")
                .replaceAll("(?i)sin\\(", "Math.sin(")
                .replaceAll("(?i)cos\\(", "Math.cos(")
                .replaceAll("(?i)tan\\(", "Math.tan(")
                .replaceAll("(?i)log\\(", "Math.log10(")
                .replaceAll("(?i)ln\\(", "Math.log(")
                .replaceAll("(?i)abs\\(", "Math.abs(")
                .replaceAll("(?i)pow\\(", "Math.pow(")
                .replaceAll("(?i)exp\\(", "Math.exp(")
                .replaceAll("(?i)floor\\(", "Math.floor(")
                .replaceAll("(?i)ceil\\(", "Math.ceil(")
                .replaceAll("(?i)round\\(", "Math.round(")
                .replaceAll("(?i)\\bpi\\b", "Math.PI")
                .replaceAll("(?i)\\be\\b", "Math.E")
                .replaceAll("\\^", "**");  // 幂运算
    }

    /**
     * 计算表达式
     */
    private double evaluateExpression(String expression) throws Exception {
        // 使用 JavaScript 引擎计算 (安全性已在前面验证)
        ScriptEngineManager manager = new ScriptEngineManager();
        ScriptEngine engine = manager.getEngineByName("JavaScript");
        
        if (engine == null) {
            // 如果没有 JS 引擎，使用简单的递归下降解析器
            return simpleEvaluate(expression);
        }

        Object result = engine.eval(expression);
        if (result instanceof Number) {
            return ((Number) result).doubleValue();
        }
        throw new RuntimeException("计算结果不是数字");
    }

    /**
     * 简单的表达式求值 (备用方案)
     */
    private double simpleEvaluate(String expression) {
        // 简化版：只支持基本的四则运算
        expression = expression.replaceAll("\\s+", "");
        
        try {
            // 尝试直接解析数字
            return Double.parseDouble(expression);
        } catch (NumberFormatException e) {
            // 支持 Math 函数
            if (expression.startsWith("Math.sqrt(")) {
                String inner = expression.substring(10, expression.length() - 1);
                return Math.sqrt(simpleEvaluate(inner));
            }
            if (expression.startsWith("Math.abs(")) {
                String inner = expression.substring(9, expression.length() - 1);
                return Math.abs(simpleEvaluate(inner));
            }
            
            // 基本运算：找最后一个 + 或 -
            int lastPlus = findLastOperator(expression, '+');
            int lastMinus = findLastOperator(expression, '-');
            int pos = Math.max(lastPlus, lastMinus);
            
            if (pos > 0) {
                char op = expression.charAt(pos);
                double left = simpleEvaluate(expression.substring(0, pos));
                double right = simpleEvaluate(expression.substring(pos + 1));
                return op == '+' ? left + right : left - right;
            }
            
            // 找 * 或 /
            int lastMul = findLastOperator(expression, '*');
            int lastDiv = findLastOperator(expression, '/');
            pos = Math.max(lastMul, lastDiv);
            
            if (pos > 0) {
                char op = expression.charAt(pos);
                double left = simpleEvaluate(expression.substring(0, pos));
                double right = simpleEvaluate(expression.substring(pos + 1));
                if (op == '/') {
                    if (right == 0) throw new ArithmeticException("除数不能为0");
                    return left / right;
                }
                return left * right;
            }
            
            throw new RuntimeException("无法解析表达式: " + expression);
        }
    }

    private int findLastOperator(String expr, char op) {
        int depth = 0;
        for (int i = expr.length() - 1; i >= 0; i--) {
            char c = expr.charAt(i);
            if (c == ')') depth++;
            else if (c == '(') depth--;
            else if (c == op && depth == 0) return i;
        }
        return -1;
    }
}
