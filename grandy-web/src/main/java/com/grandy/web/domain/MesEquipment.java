package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;
import org.springframework.lang.Nullable;

import java.time.LocalDateTime;

/**
 * 设备台账表对象 mes_equipment
 */
@Entity
@Table(name = "mes_equipment")
public interface MesEquipment extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @Key
    String equipmentCode();

    String equipmentName();

    @Nullable
    String model();

    @Nullable
    @ManyToOne
    @JoinColumn(name = "workstation_id")
    MesWorkstation workstation();

    @Default("IDLE")
    String status();

    @Nullable
    String ownerName();

    @Nullable
    LocalDateTime lastInspectionTime();

    @Default("0")
    @LogicalDeleted("2")
    int delFlag();
}
