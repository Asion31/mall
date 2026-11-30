package com.macro.mall.portal.ai.comments.strategy;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * 输出校验器：模型输出必须逐层通过校验，任何一层不通过就抛出异常，
 * 由策略转换成 UNSUPPORTED。责任链模式把“结构、标签、引文”三类检查拆开。
 */
public interface TopicOutputValidator {

    void validate(JsonNode root, String source);
}
