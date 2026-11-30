package com.macro.mall.sdc.e6;

import com.macro.mall.model.OmsCartItem;
import com.macro.mall.model.PmsProductFullReduction;
import com.macro.mall.model.PmsProductLadder;
import com.macro.mall.model.PmsSkuStock;
import com.macro.mall.portal.domain.CartPromotionItem;
import com.macro.mall.portal.domain.PromotionProduct;
import com.macro.mall.portal.promotion.FullReductionPromotionStrategy;
import com.macro.mall.portal.promotion.LadderDiscountPromotionStrategy;
import com.macro.mall.portal.promotion.NoPromotionStrategy;
import com.macro.mall.portal.promotion.PromotionContext;
import com.macro.mall.portal.promotion.PromotionStrategy;
import com.macro.mall.portal.promotion.PromotionStrategyFactory;
import com.macro.mall.portal.promotion.SingleProductPromotionStrategy;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 实验6 模块一：促销计算重构后的离线验证。
 *
 * <p>不启动 Spring、不连数据库，直接构造促销配置，验证四个策略的计算结果、
 * 未达门槛时的兜底行为，以及工厂对未知类型的兜底。
 */
class PromotionStrategyTest {

    private final PromotionStrategyFactory factory = new PromotionStrategyFactory(List.of(
            new SingleProductPromotionStrategy(),
            new LadderDiscountPromotionStrategy(),
            new FullReductionPromotionStrategy(),
            new NoPromotionStrategy()));

    @Test
    void factoryRegistersFourStrategiesAndFallsBackToNoPromotion() {
        assertEquals(4, factory.size());
        assertSame(NoPromotionStrategy.class, factory.get(99).getClass());
        assertSame(NoPromotionStrategy.class, factory.get(null).getClass());
        assertSame(SingleProductPromotionStrategy.class, factory.get(1).getClass());
    }

    @Test
    void singleProductPromotionUsesPromotionPrice() {
        PromotionProduct product = product(1, sku(100L, "100", "80"));
        List<CartPromotionItem> result = factory.get(1).apply(cart(100L, 1), new PromotionContext(product, cart(100L, 1)));
        assertEquals(1, result.size());
        assertEquals("单品促销", result.get(0).getPromotionMessage());
        assertEquals(0, new BigDecimal("20").compareTo(result.get(0).getReduceAmount()));
        assertEquals(0, new BigDecimal("100").compareTo(result.get(0).getPrice()));
    }

    @Test
    void ladderDiscountAppliesMatchingLadder() {
        PromotionProduct product = product(3, sku(100L, "100", "100"));
        product.setProductLadderList(List.of(ladder(2, "0.95"), ladder(3, "0.9")));
        List<OmsCartItem> items = new ArrayList<>();
        items.addAll(cart(100L, 2));
        items.addAll(cart(100L, 1));
        List<CartPromotionItem> result = factory.get(3).apply(items, new PromotionContext(product, items));
        assertEquals(3, result.size());
        assertTrue(result.get(0).getPromotionMessage().contains("满3件"));
        assertEquals(0, new BigDecimal("10").compareTo(result.get(0).getReduceAmount()));
    }

    @Test
    void ladderBelowThresholdFallsBackToNoReduction() {
        PromotionProduct product = product(3, sku(100L, "100", "100"));
        product.setProductLadderList(List.of(ladder(3, "0.9")));
        List<CartPromotionItem> result = factory.get(3).apply(cart(100L, 1), new PromotionContext(product, cart(100L, 1)));
        assertEquals("无优惠", result.get(0).getPromotionMessage());
        assertEquals(0, BigDecimal.ZERO.compareTo(result.get(0).getReduceAmount()));
    }

    @Test
    void fullReductionSplitsBySkuAmountRatio() {
        PromotionProduct product = product(4, sku(100L, "100", "100"));
        product.setProductFullReductionList(List.of(reduction("200", "30"), reduction("100", "10")));
        List<OmsCartItem> items = cart(100L, 2);
        List<CartPromotionItem> result = factory.get(4).apply(items, new PromotionContext(product, items));
        assertEquals(2, result.size());
        assertTrue(result.get(0).getPromotionMessage().contains("满200元"));
        assertEquals(0, new BigDecimal("15").compareTo(result.get(0).getReduceAmount()));
    }

    @Test
    void fullReductionBelowThresholdAndUnknownTypeBothYieldNoReduction() {
        PromotionProduct product = product(4, sku(100L, "100", "100"));
        product.setProductFullReductionList(List.of(reduction("300", "50")));
        List<CartPromotionItem> result = factory.get(4).apply(cart(100L, 1), new PromotionContext(product, cart(100L, 1)));
        assertEquals("无优惠", result.get(0).getPromotionMessage());
        assertEquals(0, BigDecimal.ZERO.compareTo(result.get(0).getReduceAmount()));

        List<CartPromotionItem> fallback = factory.get(99).apply(cart(100L, 1), new PromotionContext(product, cart(100L, 1)));
        assertEquals("无优惠", fallback.get(0).getPromotionMessage());
    }

    private PromotionProduct product(int promotionType, PmsSkuStock... skus) {
        PromotionProduct product = new PromotionProduct();
        product.setId(1L);
        product.setPromotionType(promotionType);
        product.setGiftPoint(10);
        product.setGiftGrowth(10);
        product.setSkuStockList(List.of(skus));
        product.setProductLadderList(List.of());
        product.setProductFullReductionList(List.of());
        return product;
    }

    private PmsSkuStock sku(Long id, String price, String promotionPrice) {
        PmsSkuStock sku = new PmsSkuStock();
        sku.setId(id);
        sku.setPrice(new BigDecimal(price));
        sku.setPromotionPrice(new BigDecimal(promotionPrice));
        sku.setStock(100);
        sku.setLockStock(10);
        return sku;
    }

    private PmsProductLadder ladder(int count, String discount) {
        PmsProductLadder ladder = new PmsProductLadder();
        ladder.setCount(count);
        ladder.setDiscount(new BigDecimal(discount));
        return ladder;
    }

    private PmsProductFullReduction reduction(String fullPrice, String reducePrice) {
        PmsProductFullReduction reduction = new PmsProductFullReduction();
        reduction.setFullPrice(new BigDecimal(fullPrice));
        reduction.setReducePrice(new BigDecimal(reducePrice));
        return reduction;
    }

    private List<OmsCartItem> cart(Long skuId, int quantity) {
        List<OmsCartItem> items = new ArrayList<>();
        for (int i = 0; i < quantity; i++) {
            OmsCartItem item = new OmsCartItem();
            item.setProductId(1L);
            item.setProductSkuId(skuId);
            item.setQuantity(1);
            items.add(item);
        }
        return items;
    }
}

