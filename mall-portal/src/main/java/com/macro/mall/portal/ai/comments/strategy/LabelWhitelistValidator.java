package com.macro.mall.portal.ai.comments.strategy;

import com.fasterxml.jackson.databind.JsonNode;
import com.macro.mall.portal.ai.comments.CommentTopicService.Topic;

/** 标签白名单检查：只接受 QUALITY、LOGISTICS、AFTER_SALES、OTHER。 */
public class LabelWhitelistValidator implements TopicOutputValidator {

    @Override
    public void validate(JsonNode root, String source) {
        if (!"classify".equals(root.path("action").asText(""))) {
            return;
        }
        for (JsonNode item : root.get("topics")) {
            String label = item.path("label").asText("");
            try {
                Topic.valueOf(label);
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("越界标签: " + label);
            }
        }
    }
}
