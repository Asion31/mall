package com.macro.mall.portal.promotion;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 促销策略工厂：启动时把所有策略按类型编号登记，运行期按 promotion_type 取用。
 *
 * <p>新增促销类型只需增加一个策略 Bean，不用改工厂和 Service 的 if/else；
 * 未知类型统一返回兜底策略，保证不会出现 NPE。
 */
@Component
public class PromotionStrategyFactory {

    private final Map<Integer, PromotionStrategy> strategies = new HashMap<>();
    private final PromotionStrategy fallback;

    public PromotionStrategyFactory(List<PromotionStrategy> strategyList) {
        for (PromotionStrategy strategy : strategyList) {
            strategies.put(strategy.promotionType(), strategy);
        }
        this.fallback = strategies.getOrDefault(new NoPromotionStrategy().promotionType(), new NoPromotionStrategy());
    }

    public PromotionStrategy get(Integer promotionType) {
        if (promotionType == null) {
            return fallback;
        }
        return strategies.getOrDefault(promotionType, fallback);
    }

    public int size() {
        return strategies.size();
    }
}
