package com.grandy.web.service;

import com.grandy.web.domain.dto.MesWorkOrderDetailView;
import org.babyfish.jimmer.sql.JSqlClient;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MesWorkOrderZplTest {

    @Test
    void generateZplLabel_containsCode128AndQrCommands() {
        JSqlClient sqlClient = mock(JSqlClient.class);
        MesWorkOrderDetailView view = mock(MesWorkOrderDetailView.class);
        when(view.getOrderNo()).thenReturn("WO20261217999");
        when(view.getMaterialCode()).thenReturn("MAT-FIN-001");
        when(view.getMaterialName()).thenReturn("GD-3000");
        when(view.getPlanQty()).thenReturn(new BigDecimal("120.00"));
        when(view.getUnit()).thenReturn("SET");
        when(sqlClient.findById(MesWorkOrderDetailView.class, 99L)).thenReturn(view);

        MesWorkOrderService service = new MesWorkOrderService(sqlClient);
        String zpl = service.generateZplLabel(99L);

        assertTrue(zpl.startsWith("^XA"));
        assertTrue(zpl.endsWith("^XZ"));
        assertTrue(zpl.contains("^BCN,65,Y,N,N^FDWO20261217999^FS"));
        assertTrue(zpl.contains("^BQN,2,5^FDQA,MES:WO:WO20261217999^FS"));
        assertTrue(zpl.contains("120 SET"));
    }
}
