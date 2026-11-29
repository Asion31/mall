package com.macro.mall.sdc.e2;

import com.macro.mall.mapper.CmsPrefrenceAreaMapper;
import com.macro.mall.model.CmsPrefrenceArea;
import com.macro.mall.model.CmsPrefrenceAreaExample;
import com.macro.mall.service.CmsPrefrenceAreaService;
import com.macro.mall.service.impl.CmsPrefrenceAreaServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SDCE204PrefrenceAreaTest {
    @Test
    void listAllPreservesEmptyAndOrderedResultsAndEmptyExample() {
        CmsPrefrenceAreaMapper mapper = mock(CmsPrefrenceAreaMapper.class);
        CmsPrefrenceArea first = new CmsPrefrenceArea();
        first.setId(1L);
        first.setName("Area A");
        CmsPrefrenceArea second = new CmsPrefrenceArea();
        second.setId(2L);
        second.setName("Area B");
        when(mapper.selectByExample(any())).thenReturn(Collections.emptyList()).thenReturn(List.of(first, second));

        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.registerBean(CmsPrefrenceAreaMapper.class, () -> mapper);
            context.register(CmsPrefrenceAreaServiceImpl.class);
            context.refresh();
            CmsPrefrenceAreaService service = context.getBean(CmsPrefrenceAreaService.class);

            assertTrue(service.listAll().isEmpty());
            List<CmsPrefrenceArea> secondResult = service.listAll();
            assertEquals(2, secondResult.size());
            assertEquals("Area A", secondResult.get(0).getName());
            assertEquals("Area B", secondResult.get(1).getName());
        }
        verify(mapper, times(2)).selectByExample(argThat((CmsPrefrenceAreaExample ex) ->
                ex != null && ex.getOredCriteria().isEmpty() && ex.getOrderByClause() == null));
    }
}
