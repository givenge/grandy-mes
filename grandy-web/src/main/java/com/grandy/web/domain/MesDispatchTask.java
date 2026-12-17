package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;
import org.springframework.lang.Nullable;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 工位排产与派工任务表对象 mes_dispatch_task
 */
@Entity
@Table(name = "mes_dispatch_task")
public interface MesDispatchTask extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @Key
    String taskNo();

    @ManyToOne
    @JoinColumn(name = "work_order_id")
    MesWorkOrder workOrder();

    @ManyToOne
    @JoinColumn(name = "process_id")
    MesProcess process();

    @Nullable
    @ManyToOne
    @JoinColumn(name = "workshop_id")
    MesWorkshop workshop();

    @Nullable
    @ManyToOne
    @JoinColumn(name = "workstation_id")
    MesWorkstation workstation();

    @Nullable
    @ManyToOne
    @JoinColumn(name = "equipment_id")
    MesEquipment equipment();

    @Default("白班")
    String shiftName();

    @Nullable
    String operatorName();

    @Default("0")
    BigDecimal planQty();

    @Default("0")
    BigDecimal completedQty();

    LocalDateTime planStartTime();

    LocalDateTime planEndTime();

    @Nullable
    LocalDateTime actualStartTime();

    @Nullable
    LocalDateTime actualEndTime();

    @Default("5")
    int priority();

    @Default("PENDING")
    String status();
}
