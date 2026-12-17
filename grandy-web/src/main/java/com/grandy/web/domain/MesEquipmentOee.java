package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;
import org.springframework.lang.Nullable;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 设备OEE运行统计表对象 mes_equipment_oee
 */
@Entity
@Table(name = "mes_equipment_oee")
public interface MesEquipmentOee extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @ManyToOne
    @JoinColumn(name = "equipment_id")
    MesEquipment equipment();

    LocalDate recordDate();

    @Default("白班")
    String shiftName();

    @Default("480")
    int plannedMinutes();

    @Default("0")
    int downtimeMinutes();

    @Nullable
    String downtimeReason();

    @Default("60.00")
    BigDecimal idealCycleSec();

    @Default("0")
    int totalOutput();

    @Default("0")
    int goodOutput();

    @Default("0.00")
    BigDecimal availabilityRate();

    @Default("0.00")
    BigDecimal performanceRate();

    @Default("0.00")
    BigDecimal qualityRate();

    @Default("0.00")
    BigDecimal oeeRate();

    @Default("MANUAL")
    String sourceType();
}
