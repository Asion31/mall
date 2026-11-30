package com.macro.mall.portal.ai.comments.strategy;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

/**
 * 校验责任链：按顺序执行结构、数组、标签、引文四类检查，遇到第一个失败立即中断。
 */
public class TopicValidationChain implements TopicOutputValidator {

    private final List<TopicOutputValidator> validators;

    public TopicValidationChain(List<TopicOutputValidator> validators) {
        this.validators = List.copyOf(validators);
    }

    @Override
    public void validate(JsonNode root, String source) {
        for (TopicOutputValidator validator : validators) {
            validator.validate(root, source);
        }
    }

    public static TopicValidationChain standard() {
        return new TopicValidationChain(List.of(
                new JsonShapeValidator(),
                new TopicArrayValidator(),
                new LabelWhitelistValidator(),
                new EvidenceQuoteValidator()));
    }

    public int size() {
        return validators.size();
    }
}
