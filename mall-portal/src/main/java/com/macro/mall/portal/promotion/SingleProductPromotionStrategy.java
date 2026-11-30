package com.macro.mall.portal.promotion;

import com.macro.mall.model.OmsCartItem;
import com.macro.mall.model.PmsSkuStock;
import com.macro.mall.portal.domain.CartPromotionItem;

import java.math.BigDecimal;

/**
 * 单品促销（promotion_type = 1）：原价减去促销价。
 */
public class SingleProductPromotionStrategy extends AbstractPromotionStrategy {

    @Override
    public int promotionType() {
        return 1;
    }

    @Override
    protected void decorate(CartPromotionItem row, OmsCartItem item, PromotionContext context) {
        PmsSkuStock sku = context.sku(item.getProductSkuId());
        if (sku == null || sku.getPromotionPrice() == null) {
            noReduction(row);
            return;
        }
        row.setPromotionMessage("单品促销");
        row.setReduceAmount(sku.getPrice().subtract(sku.getPromotionPrice()));
    }
}
