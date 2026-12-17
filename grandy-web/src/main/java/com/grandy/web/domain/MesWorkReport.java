package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;
import org.springframework.lang.Nullable;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 工序报工表对象 mes_work_report
 */
@Entity
@Table(name = "mes_work_report")
public interface MesWorkReport extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @Key
    String reportNo();

    @ManyToOne
    @JoinColumn(name = "work_order_id")
    MesWorkOrder workOrder();

    @Nullable
    @ManyToOne
    @JoinColumn(name = "process_id")
    MesProcess process();

    @Nullable
    @ManyToOne
    @JoinColumn(name = "workstation_id")
    MesWorkstation workstation();

    @Nullable
    String operatorName();

    @Default("0")
    BigDecimal qualifiedQty();

    @Default("0")
    BigDecimal unqualifiedQty();

    @Default("0")
    BigDecimal workHours();

    @Nullable
    String batchNo();

    LocalDateTime reportTime();
}
