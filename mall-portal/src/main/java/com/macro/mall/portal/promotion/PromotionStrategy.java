package com.macro.mall.portal.promotion;

import com.macro.mall.model.OmsCartItem;
import com.macro.mall.portal.domain.CartPromotionItem;

import java.util.List;

/**
 * 促销策略：一种促销类型 = 一个策略实现。
 */
public interface PromotionStrategy {

    /** 该策略对应的促销类型编号，与 pms_product.promotion_type 一致。 */
    int promotionType();

    /** 计算当前 SPU 下所有购物车条目的促销结果。 */
    List<CartPromotionItem> apply(List<OmsCartItem> items, PromotionContext context);
}
