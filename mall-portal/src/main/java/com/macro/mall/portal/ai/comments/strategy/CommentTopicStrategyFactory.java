package com.macro.mall.portal.ai.comments.strategy;

/**
 * 分类策略工厂：按配置名选择规则或模型路径。
 *
 * <p>与模型调用失败的语义分开：工厂只在“启动配置写错”时抛异常，
 * 运行期模型不可用仍由 LLM 策略返回 UNAVAILABLE，不会被悄悄换成规则结果。
 */
public class CommentTopicStrategyFactory {

    public static final String MODE_RULE = "rule";
    public static final String MODE_LLM = "llm";

    private final CommentTopicStrategy rule;
    private final CommentTopicStrategy llm;

    public CommentTopicStrategyFactory(CommentTopicStrategy rule, CommentTopicStrategy llm) {
        this.rule = rule;
        this.llm = llm;
    }

    public CommentTopicStrategy get(String mode) {
        if (MODE_RULE.equalsIgnoreCase(mode)) {
            return rule;
        }
        if (MODE_LLM.equalsIgnoreCase(mode)) {
            return llm;
        }
        throw new IllegalArgumentException("未知分类模式: " + mode);
    }
}
