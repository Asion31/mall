package com.macro.mall.portal.promotion;

import com.macro.mall.model.OmsCartItem;
import com.macro.mall.model.PmsSkuStock;
import com.macro.mall.portal.domain.PromotionProduct;

import java.math.BigDecimal;
import java.util.List;

/**
 * 促销计算的上下文：把“商品促销配置 + 购物车条目”包装起来，
 * 让各个策略只关心自己的优惠规则，不再各自去查 SKU、算总数。
 */
public class PromotionContext {

    private final PromotionProduct product;
    private final List<OmsCartItem> items;

    public PromotionContext(PromotionProduct product, List<OmsCartItem> items) {
        this.product = product;
        this.items = items;
    }

    public PromotionProduct product() {
        return product;
    }

    public PmsSkuStock sku(Long skuId) {
        for (PmsSkuStock sku : product.getSkuStockList()) {
            if (skuId.equals(sku.getId())) {
                return sku;
            }
        }
        return null;
    }

    public int count() {
        int count = 0;
        for (OmsCartItem item : items) {
            count += item.getQuantity();
        }
        return count;
    }

    /** 当前 SPU 下所有 SKU 的原价总额，满减策略用它判断门槛。 */
    public BigDecimal totalAmount() {
        BigDecimal amount = BigDecimal.ZERO;
        for (OmsCartItem item : items) {
            PmsSkuStock sku = sku(item.getProductSkuId());
            if (sku == null) {
                continue;
            }
            amount = amount.add(sku.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
        }
        return amount;
    }
}
