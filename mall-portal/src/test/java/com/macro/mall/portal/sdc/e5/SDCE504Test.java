package com.macro.mall.portal.sdc.e5;

import com.macro.mall.portal.service.MemberReadHistoryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;

/**
 * E5‑04 浏览记录清空基线契约测试
 * 离线Mock测试，不需要MySQL/MongoDB数据库，锁定接口契约，E6改造回归使用
 * E5不运行真实业务逻辑，只校验接口方法签名存在
 */
@ExtendWith(MockitoExtension.class)
public class SDCE504Test {

    @Mock
    private MemberReadHistoryService readHistoryService;

    /**
     * 基线契约1：clear方法签名存在，可以被调用
     */
    @Test
    void testClearMethodContract() {
        assertNotNull(readHistoryService);
        doNothing().when(readHistoryService).clear();
        readHistoryService.clear();
        verify(readHistoryService).clear();
    }

    /**
     * 基线契约2：list分页查询方法签名存在，可以被调用
     */
    @Test
    void testListMethodContract() {

        assertNotNull(readHistoryService);
        readHistoryService.list(1,10);
        verify(readHistoryService).list(1,10);
    }
}
