package com.macro.mall.portal.promotion;

import com.macro.mall.model.OmsCartItem;
import com.macro.mall.portal.domain.CartPromotionItem;

/**
 * 无优惠（promotion_type = 0 或未知类型）：兜底策略。
 *
 * <p>重构前这里混在 calcCartPromotion 的 else 分支里，新增促销类型时很容易漏改；
 * 现在未知类型统一落到本策略，行为明确且可测试。
 */
public class NoPromotionStrategy extends AbstractPromotionStrategy {

    @Override
    public int promotionType() {
        return 0;
    }

    @Override
    protected void decorate(CartPromotionItem row, OmsCartItem item, PromotionContext context) {
        noReduction(row);
    }
}
