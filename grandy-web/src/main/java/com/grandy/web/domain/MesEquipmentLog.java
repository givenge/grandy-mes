package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;
import org.springframework.lang.Nullable;

import java.time.LocalDateTime;

/**
 * 设备点检与报修记录表对象 mes_equipment_log
 */
@Entity
@Table(name = "mes_equipment_log")
public interface MesEquipmentLog extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @ManyToOne
    @JoinColumn(name = "equipment_id")
    MesEquipment equipment();

    @Default("INSPECTION")
    String logType();

    @Default("OPEN")
    String status();

    String content();

    @Nullable
    String result();

    @Nullable
    String operatorName();

    LocalDateTime logTime();
}
