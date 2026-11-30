package com.macro.mall.portal.ai.comments.strategy;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

/** 结构性检查：必须是 JSON 对象，action 合法，除 action/topics 外不允许别的字段。 */
public class JsonShapeValidator implements TopicOutputValidator {

    private static final List<String> ACTIONS = List.of("classify", "needs_input", "unsupported");

    @Override
    public void validate(JsonNode root, String source) {
        if (root == null || !root.isObject()) {
            throw new IllegalArgumentException("顶层不是对象");
        }
        String action = root.path("action").asText("");
        if (!ACTIONS.contains(action)) {
            throw new IllegalArgumentException("未知 action: " + action);
        }
        List<String> allowed = "classify".equals(action) ? List.of("action", "topics") : List.of("action");
        root.fieldNames().forEachRemaining(name -> {
            if (!allowed.contains(name)) {
                throw new IllegalArgumentException("多余字段: " + name);
            }
        });
    }
}
