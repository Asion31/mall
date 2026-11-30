package com.macro.mall.portal.ai.comments.strategy;

import com.fasterxml.jackson.databind.JsonNode;

/** 引文检查：每个主题的 evidence 必须是非空、且真的出现在原文里的连续片段。 */
public class EvidenceQuoteValidator implements TopicOutputValidator {

    private static final int MAX_QUOTE_LENGTH = 200;

    @Override
    public void validate(JsonNode root, String source) {
        if (!"classify".equals(root.path("action").asText(""))) {
            return;
        }
        for (JsonNode item : root.get("topics")) {
            String quote = item.path("evidence").asText("");
            if (quote.isEmpty() || quote.length() > MAX_QUOTE_LENGTH || !source.contains(quote)) {
                throw new IllegalArgumentException("evidence 不在原文: " + quote);
            }
        }
    }
}
