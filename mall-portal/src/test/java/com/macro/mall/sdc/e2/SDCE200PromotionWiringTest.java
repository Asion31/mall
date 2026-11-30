package com.macro.mall.sdc.e2;

import com.macro.mall.model.SmsCoupon;
import com.macro.mall.portal.dao.PortalProductDao;
import com.macro.mall.portal.domain.CartProduct;
import com.macro.mall.portal.domain.PromotionProduct;
import com.macro.mall.portal.service.impl.OmsPromotionServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SDCE200PromotionWiringTest {
@Test
void directConstructorAndSpringSingleFinalDependencyContract() throws Exception {
    AtomicInteger calls = new AtomicInteger();
    PortalProductDao dao = new PortalProductDao() {
        @Override
        public CartProduct getCartProduct(Long id) {
            throw new UnsupportedOperationException("unexpected getCartProduct call");
        }

        @Override
        public List<PromotionProduct> getPromotionProductList(List<Long> ids) {
            assertTrue(ids.isEmpty());
            calls.incrementAndGet();
            return Collections.emptyList();
        }

        @Override
        public List<SmsCoupon> getAvailableCouponList(Long productId, Long productCategoryId) {
            throw new UnsupportedOperationException("unexpected getAvailableCouponList call");
        }
    };

    assertEquals(1, OmsPromotionServiceImpl.class.getDeclaredConstructors().length);
    assertTrue(Modifier.isFinal(OmsPromotionServiceImpl.class.getDeclaredField("portalProductDao").getModifiers()));
    OmsPromotionServiceImpl direct = new OmsPromotionServiceImpl(dao);
    assertTrue(direct.calcCartPromotion(Collections.emptyList()).isEmpty());

    try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
        context.registerBean(PortalProductDao.class, () -> dao);
        context.register(OmsPromotionServiceImpl.class);
        context.refresh();
        OmsPromotionServiceImpl service = context.getBean(OmsPromotionServiceImpl.class);
        assertTrue(service.calcCartPromotion(Collections.emptyList()).isEmpty());
        assertEquals(2, calls.get());
    }
}
}
