package com.macro.mall.portal.ai.comments;

import com.macro.mall.portal.ai.comments.strategy.LlmTopicStrategy;
import com.macro.mall.portal.llm.LlmClient;

/**
 * LLM 路径的门面类：保留改造前的构造方式与对外契约，内部改为委托
 * {@link LlmTopicStrategy}（策略 + 责任链）。
 *
 * <p>重构前提示词、调用、解析、校验、状态映射全挤在 classify/parse 两个长方法里；
 * 现在校验规则下沉到 {@code TopicValidationChain} 的四个校验器，本类只做空文本分流，
 * 不再承担第二个职责。
 */
public class LlmCommentTopicService implements CommentTopicService {

    private final ExistingCommentTopicService existing;
    private final LlmTopicStrategy strategy;

    public LlmCommentTopicService(ExistingCommentTopicService existing, LlmClient client) {
        this.existing = existing;
        this.strategy = new LlmTopicStrategy(client);
    }

    @Override
    public Result classify(String text) {
        if (text == null || text.isBlank()) {
            return existing.classify(text);
        }
        return strategy.classify(text);
    }
}
