package com.macro.mall.portal.promotion;

import com.macro.mall.model.OmsCartItem;
import com.macro.mall.model.PmsSkuStock;
import com.macro.mall.portal.domain.CartPromotionItem;
import org.springframework.beans.BeanUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 促销策略的模板：先统一补齐“每个购物车条目都要有的字段”，
 * 再由子类只负责“这一种促销怎么打折、提示语怎么写”。
 *
 * <p>重构前的 calcCartPromotion 在四种分支里各写一遍 BeanUtils.copyProperties、
 * 库存、积分、成长值，任何一处漏填都要改四个地方；模板方法把它们收敛到一处。
 */
public abstract class AbstractPromotionStrategy implements PromotionStrategy {

    @Override
    public final List<CartPromotionItem> apply(List<OmsCartItem> items, PromotionContext context) {
        List<CartPromotionItem> result = new ArrayList<>(items.size());
        for (OmsCartItem item : items) {
            CartPromotionItem row = baseRow(item, context);
            decorate(row, item, context);
            result.add(row);
        }
        return result;
    }

    /** 子类实现：计算优惠金额与提示语，未达门槛时调用 {@link #noReduction}。 */
    protected abstract void decorate(CartPromotionItem row, OmsCartItem item, PromotionContext context);

    protected void noReduction(CartPromotionItem row) {
        row.setPromotionMessage("无优惠");
        row.setReduceAmount(BigDecimal.ZERO);
    }

    private CartPromotionItem baseRow(OmsCartItem item, PromotionContext context) {
        CartPromotionItem row = new CartPromotionItem();
        BeanUtils.copyProperties(item, row);
        PmsSkuStock sku = context.sku(item.getProductSkuId());
        if (sku != null) {
            row.setPrice(sku.getPrice());
            row.setRealStock(sku.getStock() - sku.getLockStock());
        }
        row.setReduceAmount(BigDecimal.ZERO);
        row.setIntegration(context.product().getGiftPoint());
        row.setGrowth(context.product().getGiftGrowth());
        return row;
    }
}
