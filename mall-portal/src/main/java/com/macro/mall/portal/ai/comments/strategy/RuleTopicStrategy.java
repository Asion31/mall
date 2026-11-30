package com.macro.mall.portal.ai.comments.strategy;

import com.macro.mall.portal.ai.comments.CommentTopicService;
import com.macro.mall.portal.ai.comments.ExistingCommentTopicService;

/**
 * 规则策略：包装原有的短语表实现，行为与改造前完全一致。
 */
public class RuleTopicStrategy implements CommentTopicStrategy {

    private final ExistingCommentTopicService existing;

    public RuleTopicStrategy(ExistingCommentTopicService existing) {
        this.existing = existing;
    }

    @Override
    public String name() {
        return "rule";
    }

    @Override
    public CommentTopicService.Result classify(String text) {
        return existing.classify(text);
    }
}
