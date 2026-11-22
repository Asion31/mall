package com.macro.mall.portal.sdc.e6;

import com.macro.mall.model.UmsMember;
import com.macro.mall.portal.domain.MemberReadHistory;
import com.macro.mall.portal.repository.MemberReadHistoryRepository;
import com.macro.mall.portal.service.impl.MemberReadHistoryServiceImpl;
import com.macro.mall.portal.service.UmsMemberService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.lang.reflect.Field;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(MockitoExtension.class)
public class ReadHistoryExpireTest {
    @Mock
    private MemberReadHistoryRepository historyRepository;
    @Mock
    private UmsMemberService memberService;

    @InjectMocks
    private MemberReadHistoryServiceImpl readHistoryService;

    @Test
    void testList_FilterExpireRecord() throws NoSuchFieldException, IllegalAccessException {
        // 反射手动给@Value字段holdDay赋值30，解决Mockito不会注入@Value的NPE问题
        Field holdDayField = MemberReadHistoryServiceImpl.class.getDeclaredField("holdDay");
        holdDayField.setAccessible(true);
        holdDayField.set(readHistoryService,30);

        //mock登录会员
        UmsMember mockMember = new UmsMember();
        mockMember.setId(1001L);
        when(memberService.getCurrentMember()).thenReturn(mockMember);

        Integer pageNum = 1;
        Integer pageSize = 10;
        Pageable pageable = PageRequest.of(pageNum-1, pageSize);

        //构造未过期记录：20天前
        MemberReadHistory validRecord = new MemberReadHistory();
        validRecord.setId("2");
        validRecord.setMemberId(1001L);
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, -20);
        validRecord.setCreateTime(cal.getTime());

        List<MemberReadHistory> list = Collections.singletonList(validRecord);
        Page<MemberReadHistory> mockPage = new PageImpl<>(list, pageable, 1);

        when(historyRepository.findByMemberIdAndCreateTimeGreaterThanEqualOrderByCreateTimeDesc(
                any(), any(Date.class), any(Pageable.class))).thenReturn(mockPage);

        Page<MemberReadHistory> resultPage = readHistoryService.list(pageNum, pageSize);
        assertEquals(1, resultPage.getTotalElements());
        assertEquals("2", resultPage.getContent().get(0).getId());
    }

    //E5基线回归：批量删除功能不受改动影响
    @Test
    void testDeleteOldFunc() {
        List<String> ids = List.of("1");
        doNothing().when(historyRepository).deleteAll(any());
        int res = readHistoryService.delete(ids);
        assertEquals(1, res);
    }
}
