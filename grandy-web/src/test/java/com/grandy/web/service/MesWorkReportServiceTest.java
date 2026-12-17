package com.grandy.web.service;

import com.grandy.web.domain.MesWorkOrder;
import com.grandy.web.domain.MesWorkOrderDraft;
import org.babyfish.jimmer.sql.JSqlClient;
import org.babyfish.jimmer.sql.ast.mutation.SimpleEntitySaveCommand;
import org.babyfish.jimmer.sql.ast.mutation.SimpleSaveResult;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MesWorkReportServiceTest {

    @SuppressWarnings("unchecked")
    @Test
    void applyWorkOrderDelta_accumulatesAndRollsBackCompletedStatus() {
        JSqlClient sqlClient = mock(JSqlClient.class);
        SimpleEntitySaveCommand<MesWorkOrder> saveCmd = mock(SimpleEntitySaveCommand.class);
        when(sqlClient.saveCommand(any(MesWorkOrder.class))).thenReturn(saveCmd);
        when(saveCmd.setMode(any())).thenReturn(saveCmd);
        when(saveCmd.execute()).thenReturn(mock(SimpleSaveResult.class));

        MesWorkReportService service = new MesWorkReportService(sqlClient);
        LocalDateTime now = LocalDateTime.now();

        // 1) Released -> Completed when qualified reaches planQty
        MesWorkOrder releasedOrder = MesWorkOrderDraft.$.produce(d -> {
            d.setId(10L);
            d.setPlanQty(new BigDecimal("100"));
            d.setCompletedQty(new BigDecimal("80"));
            d.setScrapQty(new BigDecimal("2"));
            d.setStatus(MesWorkOrderService.STATUS_RELEASED);
            d.setActualStartTime(null);
            d.setActualEndTime(null);
        });
        service.applyWorkOrderDelta(releasedOrder, new BigDecimal("20"), new BigDecimal("1"), now);

        ArgumentCaptor<MesWorkOrder> captor = ArgumentCaptor.forClass(MesWorkOrder.class);
        verify(sqlClient, times(1)).saveCommand(captor.capture());
        MesWorkOrder saved1 = captor.getValue();
        assertEquals(new BigDecimal("100"), saved1.completedQty());
        assertEquals(new BigDecimal("3"), saved1.scrapQty());
        assertEquals(MesWorkOrderService.STATUS_COMPLETED, saved1.status());
        assertNotNull(saved1.actualStartTime());
        assertNotNull(saved1.actualEndTime());

        // 2) Reversal (delete report): Completed -> IN_PROGRESS and floor at 0
        MesWorkOrder completedOrder = MesWorkOrderDraft.$.produce(d -> {
            d.setId(10L);
            d.setPlanQty(new BigDecimal("100"));
            d.setCompletedQty(new BigDecimal("100"));
            d.setScrapQty(new BigDecimal("3"));
            d.setStatus(MesWorkOrderService.STATUS_COMPLETED);
            d.setActualStartTime(now.minusHours(2));
            d.setActualEndTime(now);
        });
        service.applyWorkOrderDelta(completedOrder, new BigDecimal("-30"), new BigDecimal("-1"), now);

        verify(sqlClient, times(2)).saveCommand(captor.capture());
        MesWorkOrder saved2 = captor.getValue();
        assertEquals(new BigDecimal("70"), saved2.completedQty());
        assertEquals(new BigDecimal("2"), saved2.scrapQty());
        assertEquals(MesWorkOrderService.STATUS_IN_PROGRESS, saved2.status());
        assertNull(saved2.actualEndTime());
    }
}
