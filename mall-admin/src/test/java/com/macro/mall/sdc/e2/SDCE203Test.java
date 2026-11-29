package com.macro.mall.sdc.e2;

import com.macro.mall.mapper.PmsProductMapper;
import com.macro.mall.service.impl.PmsProductServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SDCE203Test {
    @Test
    void updatePublishStatusReturnsUpdatedCountAndPersists() {
        PmsProductMapper mapper = mock(PmsProductMapper.class);
        when(mapper.updateByExampleSelective(any(), any())).thenReturn(2);
        PmsProductServiceImpl service = new PmsProductServiceImpl();
        ReflectionTestUtils.setField(service, "productMapper", mapper);
        assertEquals(2, service.updatePublishStatus(List.of(7L, 8L), 0));
        verify(mapper).updateByExampleSelective(any(), any());
    }
}
