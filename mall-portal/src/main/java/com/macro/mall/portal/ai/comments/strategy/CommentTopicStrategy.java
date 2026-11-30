package com.macro.mall.portal.ai.comments.strategy;

import com.macro.mall.portal.ai.comments.CommentTopicService;

/**
 * 评论主题分类策略：把“用规则分”和“用模型分”抽象成同一种可替换的实现。
 *
 * <p>重构前两条路径分别写在两个类里，调用方要自己判断该 new 哪一个；
 * 重构后由 {@link CommentTopicStrategyFactory} 按配置选择，业务层只依赖本接口。
 */
public interface CommentTopicStrategy {

    /** 策略名，用于日志与配置回显。 */
    String name();

    CommentTopicService.Result classify(String text);
}
