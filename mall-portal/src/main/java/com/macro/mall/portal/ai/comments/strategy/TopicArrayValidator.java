package com.macro.mall.portal.ai.comments.strategy;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 主题数组检查：classify 必须带非空 topics，元素只含 label/evidence，标签不重复。 */
public class TopicArrayValidator implements TopicOutputValidator {

    private static final List<String> TOPIC_FIELDS = List.of("label", "evidence");

    @Override
    public void validate(JsonNode root, String source) {
        if (!"classify".equals(root.path("action").asText(""))) {
            return;
        }
        JsonNode topics = root.get("topics");
        if (topics == null || !topics.isArray() || topics.isEmpty()) {
            throw new IllegalArgumentException("topics 缺失或不是非空数组");
        }
        Set<String> seen = new HashSet<>();
        for (JsonNode item : topics) {
            if (!item.isObject()) {
                throw new IllegalArgumentException("topics 元素不是对象");
            }
            item.fieldNames().forEachRemaining(name -> {
                if (!TOPIC_FIELDS.contains(name)) {
                    throw new IllegalArgumentException("topics 元素含未知字段: " + name);
                }
            });
            JsonNode labelNode = item.get("label");
            JsonNode evidenceNode = item.get("evidence");
            if (labelNode == null || evidenceNode == null || !labelNode.isTextual() || !evidenceNode.isTextual()) {
                throw new IllegalArgumentException("label/evidence 必须都是字符串");
            }
            if (!seen.add(labelNode.textValue())) {
                throw new IllegalArgumentException("标签重复: " + labelNode.textValue());
            }
        }
    }
}
