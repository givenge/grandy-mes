package com.grandy.web.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class MesEquipmentOeeServiceTest {

    @Test
    void calculateOee_normalShift_computesThreeRatesAndOverall() {
        // planned=480m, downtime=48m -> run=432m (90.00%)
        // idealCycle=120s, totalOutput=180 -> idealRun=21600s / 25920s = 83.33%
        // goodOutput=171 -> quality=95.00%
        // oee = 90 * 83.33 * 95 / 10000 = 71.25%
        MesEquipmentOeeService.OeeRates rates = MesEquipmentOeeService.calculateOee(
                480, 48, new BigDecimal("120.00"), 180, 171
        );
        assertEquals(new BigDecimal("90.00"), rates.availability());
        assertEquals(new BigDecimal("83.33"), rates.performance());
        assertEquals(new BigDecimal("95.00"), rates.quality());
        assertEquals(new BigDecimal("71.25"), rates.oee());
    }

    @Test
    void calculateOee_performanceCappedAt100AndZeroSafe() {
        MesEquipmentOeeService.OeeRates capped = MesEquipmentOeeService.calculateOee(
                60, 0, new BigDecimal("120"), 50, 50
        );
        assertEquals(new BigDecimal("100.00"), capped.availability());
        assertEquals(new BigDecimal("100.00"), capped.performance());
        assertEquals(new BigDecimal("100.00"), capped.quality());
        assertEquals(new BigDecimal("100.00"), capped.oee());

        MesEquipmentOeeService.OeeRates zero = MesEquipmentOeeService.calculateOee(
                0, 10, BigDecimal.ZERO, 0, 0
        );
        assertEquals(BigDecimal.ZERO, zero.availability());
        assertEquals(BigDecimal.ZERO, zero.performance());
        assertEquals(BigDecimal.ZERO, zero.quality());
        assertEquals(new BigDecimal("0.00"), zero.oee());
    }
}
