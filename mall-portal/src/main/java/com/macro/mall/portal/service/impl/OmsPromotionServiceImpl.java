package com.macro.mall.portal.service.impl;

import com.macro.mall.model.OmsCartItem;
import com.macro.mall.portal.dao.PortalProductDao;
import com.macro.mall.portal.domain.CartPromotionItem;
import com.macro.mall.portal.domain.PromotionProduct;
import com.macro.mall.portal.promotion.PromotionContext;
import com.macro.mall.portal.promotion.PromotionStrategy;
import com.macro.mall.portal.promotion.PromotionStrategyFactory;
import com.macro.mall.portal.service.OmsPromotionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 促销管理Service实现类。
 *
 * <p>重构后本类只保留“分组、查询、遍历”这条主线，具体优惠算法交给
 * {@link PromotionStrategy}，类型分发交给 {@link PromotionStrategyFactory}；
 * 原来的 promotionType == 1 / 3 / 4 / else 四段重复代码被拆成四个策略。
 */
@Service
public class OmsPromotionServiceImpl implements OmsPromotionService {

    @Autowired
    private PortalProductDao portalProductDao;

    private final PromotionStrategyFactory strategyFactory;

    public OmsPromotionServiceImpl(PromotionStrategyFactory strategyFactory) {
        this.strategyFactory = strategyFactory;
    }

    @Override
    public List<CartPromotionItem> calcCartPromotion(List<OmsCartItem> cartItemList) {
        Map<Long, List<OmsCartItem>> productCartMap = groupCartItemBySpu(cartItemList);
        List<PromotionProduct> promotionProductList = getPromotionProductList(cartItemList);
        List<CartPromotionItem> cartPromotionItemList = new ArrayList<>();
        for (Map.Entry<Long, List<OmsCartItem>> entry : productCartMap.entrySet()) {
            PromotionProduct promotionProduct = getPromotionProductById(entry.getKey(), promotionProductList);
            List<OmsCartItem> itemList = entry.getValue();
            PromotionStrategy strategy = strategyFactory.get(promotionProduct.getPromotionType());
            cartPromotionItemList.addAll(strategy.apply(itemList, new PromotionContext(promotionProduct, itemList)));
        }
        return cartPromotionItemList;
    }

    /**
     * 查询所有商品的优惠相关信息
     */
    private List<PromotionProduct> getPromotionProductList(List<OmsCartItem> cartItemList) {
        List<Long> productIdList = new ArrayList<>();
        for (OmsCartItem cartItem : cartItemList) {
            productIdList.add(cartItem.getProductId());
        }
        return portalProductDao.getPromotionProductList(productIdList);
    }

    /**
     * 以spu为单位对购物车中商品进行分组
     */
    private Map<Long, List<OmsCartItem>> groupCartItemBySpu(List<OmsCartItem> cartItemList) {
        Map<Long, List<OmsCartItem>> productCartMap = new TreeMap<>();
        for (OmsCartItem cartItem : cartItemList) {
            List<OmsCartItem> productCartItemList = productCartMap.computeIfAbsent(cartItem.getProductId(), k -> new ArrayList<>());
            productCartItemList.add(cartItem);
        }
        return productCartMap;
    }

    /**
     * 根据商品id获取商品的促销信息
     */
    private PromotionProduct getPromotionProductById(Long productId, List<PromotionProduct> promotionProductList) {
        for (PromotionProduct promotionProduct : promotionProductList) {
            if (productId.equals(promotionProduct.getId())) {
                return promotionProduct;
            }
        }
        return null;
    }
}
