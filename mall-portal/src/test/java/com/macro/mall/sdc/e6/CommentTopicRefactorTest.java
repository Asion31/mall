package com.macro.mall.sdc.e6;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.macro.mall.portal.ai.comments.CommentTopicService;
import com.macro.mall.portal.ai.comments.CommentTopicService.Result;
import com.macro.mall.portal.ai.comments.CommentTopicService.State;
import com.macro.mall.portal.ai.comments.CommentTopicService.Topic;
import com.macro.mall.portal.ai.comments.ExistingCommentTopicService;
import com.macro.mall.portal.ai.comments.strategy.CommentTopicStrategy;
import com.macro.mall.portal.ai.comments.strategy.CommentTopicStrategyFactory;
import com.macro.mall.portal.ai.comments.strategy.LlmTopicStrategy;
import com.macro.mall.portal.ai.comments.strategy.RuleTopicStrategy;
import com.macro.mall.portal.ai.comments.strategy.TopicValidationChain;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 实验6 模块二：评论主题分类改成“策略 + 责任链”之后的离线验证。
 *
 * <p>不调用真实模型：用固定返回值的 {@code LlmClient} 替身驱动策略，
 * 验证工厂选择、校验链逐层拦截、以及规则策略行为与改造前一致。
 */
class CommentTopicRefactorTest {

    private final ObjectMapper json = new ObjectMapper();

    private CommentTopicStrategyFactory factory() {
        ExistingCommentTopicService existing = new ExistingCommentTopicService();
        return new CommentTopicStrategyFactory(
                new RuleTopicStrategy(existing),
                new LlmTopicStrategy((system, input) -> "{\"action\":\"classify\",\"topics\":["
                        + "{\"label\":\"LOGISTICS\",\"evidence\":\"快递太慢\"}]}"));
    }

    @Test
    void factorySelectsStrategyByModeAndRejectsUnknownMode() {
        CommentTopicStrategyFactory factory = factory();
        assertEquals("rule", factory.get("rule").name());
        assertEquals("llm", factory.get("LLM").name());
        assertThrows(IllegalArgumentException.class, () -> factory.get("auto"));
    }

    @Test
    void ruleStrategyKeepsOriginalBehaviour() {
        Result result = factory().get("rule").classify("质量没问题，但快递太慢");
        assertEquals(State.OK, result.state());
        assertEquals(2, result.evidence().size());
        assertEquals("质量没问题", result.evidence().get(Topic.QUALITY));
    }

    @Test
    void llmStrategyReturnsQuotedTopicThroughChain() {
        Result result = factory().get("llm").classify("快递太慢，包装还行");
        assertEquals(State.OK, result.state());
        assertEquals("快递太慢", result.evidence().get(Topic.LOGISTICS));
    }

    @Test
    void validationChainHasFourOrderedValidatorsAndStopsAtFirstFailure() {
        TopicValidationChain chain = TopicValidationChain.standard();
        assertEquals(4, chain.size());
        String source = "快递太慢";

        IllegalArgumentException shape = assertThrows(IllegalArgumentException.class,
                () -> chain.validate(json.readTree("{\"action\":\"delete\"}"), source));
        assertEquals("未知 action: delete", shape.getMessage());

        IllegalArgumentException label = assertThrows(IllegalArgumentException.class,
                () -> chain.validate(json.readTree("{\"action\":\"classify\",\"topics\":["
                        + "{\"label\":\"DELETE\",\"evidence\":\"快递太慢\"}]}"), source));
        assertEquals("越界标签: DELETE", label.getMessage());

        IllegalArgumentException quote = assertThrows(IllegalArgumentException.class,
                () -> chain.validate(json.readTree("{\"action\":\"classify\",\"topics\":["
                        + "{\"label\":\"QUALITY\",\"evidence\":\"这句话不在原文\"}]}"), source));
        assertTrue(quote.getMessage().startsWith("evidence 不在原文"));
    }

    @Test
    void modelFailureStillYieldsUnavailableInsteadOfRuleResult() {
        CommentTopicStrategy strategy = new LlmTopicStrategy((system, input) -> {
            throw new IllegalStateException("timeout");
        });
        Result result = strategy.classify("快递太慢");
        assertEquals(State.UNAVAILABLE, result.state());
        assertTrue(result.evidence().isEmpty());
    }
}
