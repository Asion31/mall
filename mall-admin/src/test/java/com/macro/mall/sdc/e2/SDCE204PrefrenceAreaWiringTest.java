package com.macro.mall.sdc.e2;

import com.macro.mall.mapper.CmsPrefrenceAreaMapper;
import com.macro.mall.model.CmsPrefrenceArea;
import com.macro.mall.service.impl.CmsPrefrenceAreaServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.lang.reflect.Modifier;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SDCE204PrefrenceAreaWiringTest {
    @Test
    void directConstructorAndSpringSingleFinalDependencyContract() throws Exception {
        CmsPrefrenceAreaMapper mapper = mock(CmsPrefrenceAreaMapper.class);
        CmsPrefrenceArea item = new CmsPrefrenceArea();
        item.setId(9L);
        when(mapper.selectByExample(any())).thenReturn(List.of(item));

        assertEquals(1, CmsPrefrenceAreaServiceImpl.class.getDeclaredConstructors().length);
        assertTrue(Modifier.isFinal(CmsPrefrenceAreaServiceImpl.class.getDeclaredField("prefrenceAreaMapper").getModifiers()));
        assertEquals(1, new CmsPrefrenceAreaServiceImpl(mapper).listAll().size());

        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.registerBean(CmsPrefrenceAreaMapper.class, () -> mapper);
            context.register(CmsPrefrenceAreaServiceImpl.class);
            context.refresh();
            CmsPrefrenceAreaServiceImpl service = context.getBean(CmsPrefrenceAreaServiceImpl.class);
            assertEquals(1, service.listAll().size());
            verify(mapper, times(2)).selectByExample(any());
        }
    }
}
