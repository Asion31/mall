package com.macro.mall.portal.promotion;

import com.macro.mall.model.OmsCartItem;
import com.macro.mall.model.PmsProductFullReduction;
import com.macro.mall.model.PmsSkuStock;
import com.macro.mall.portal.domain.CartPromotionItem;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 满减（promotion_type = 4）：按 SPU 原价总额命中门槛，再按单个 SKU 金额占比分摊。
 */
public class FullReductionPromotionStrategy extends AbstractPromotionStrategy {

    @Override
    public int promotionType() {
        return 4;
    }

    @Override
    protected void decorate(CartPromotionItem row, OmsCartItem item, PromotionContext context) {
        PmsProductFullReduction reduction = matchReduction(context.totalAmount(), context);
        PmsSkuStock sku = context.sku(item.getProductSkuId());
        if (reduction == null || sku == null) {
            noReduction(row);
            return;
        }
        BigDecimal totalAmount = context.totalAmount();
        if (totalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            noReduction(row);
            return;
        }
        row.setPromotionMessage(message(reduction));
        BigDecimal share = sku.getPrice().divide(totalAmount, 4, RoundingMode.HALF_EVEN);
        row.setReduceAmount(share.multiply(reduction.getReducePrice()).setScale(2, RoundingMode.HALF_EVEN));
    }

    /** 门槛按金额从高到低排序，取第一个满足的档位。 */
    private PmsProductFullReduction matchReduction(BigDecimal totalAmount, PromotionContext context) {
        PmsProductFullReduction matched = null;
        for (PmsProductFullReduction reduction : context.product().getProductFullReductionList()) {
            if (totalAmount.compareTo(reduction.getFullPrice()) >= 0
                    && (matched == null || reduction.getFullPrice().compareTo(matched.getFullPrice()) > 0)) {
                matched = reduction;
            }
        }
        return matched;
    }

    private String message(PmsProductFullReduction reduction) {
        return "满减优惠：满" + reduction.getFullPrice() + "元，减" + reduction.getReducePrice() + "元";
    }
}
