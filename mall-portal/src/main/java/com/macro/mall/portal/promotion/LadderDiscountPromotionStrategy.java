package com.macro.mall.portal.promotion;

import com.macro.mall.model.OmsCartItem;
import com.macro.mall.model.PmsProductLadder;
import com.macro.mall.model.PmsSkuStock;
import com.macro.mall.portal.domain.CartPromotionItem;

import java.math.BigDecimal;

/**
 * 打折优惠（promotion_type = 3）：按购买件数命中阶梯折扣。
 */
public class LadderDiscountPromotionStrategy extends AbstractPromotionStrategy {

    @Override
    public int promotionType() {
        return 3;
    }

    @Override
    protected void decorate(CartPromotionItem row, OmsCartItem item, PromotionContext context) {
        PmsProductLadder ladder = matchLadder(context);
        PmsSkuStock sku = context.sku(item.getProductSkuId());
        if (ladder == null || sku == null) {
            noReduction(row);
            return;
        }
        row.setPromotionMessage(message(ladder));
        row.setReduceAmount(sku.getPrice().subtract(ladder.getDiscount().multiply(sku.getPrice())));
    }

    /** 阶梯按件数从高到低排序，取第一个满足的档位。 */
    private PmsProductLadder matchLadder(PromotionContext context) {
        int count = context.count();
        PmsProductLadder matched = null;
        for (PmsProductLadder ladder : context.product().getProductLadderList()) {
            if (count >= ladder.getCount() && (matched == null || ladder.getCount() > matched.getCount())) {
                matched = ladder;
            }
        }
        return matched;
    }

    private String message(PmsProductLadder ladder) {
        return "打折优惠：满" + ladder.getCount() + "件，打"
                + ladder.getDiscount().multiply(BigDecimal.TEN) + "折";
    }
}
