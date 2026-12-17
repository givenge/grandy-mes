package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;
import org.springframework.lang.Nullable;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 质检记录表对象 mes_quality_record
 */
@Entity
@Table(name = "mes_quality_record")
public interface MesQualityRecord extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @Key
    String recordNo();

    @ManyToOne
    @JoinColumn(name = "work_order_id")
    MesWorkOrder workOrder();

    @Nullable
    @ManyToOne
    @JoinColumn(name = "work_report_id")
    MesWorkReport workReport();

    @Default("IPQC")
    String inspectType();

    @Default("0")
    BigDecimal sampleQty();

    @Default("0")
    BigDecimal qualifiedQty();

    @Default("0")
    BigDecimal unqualifiedQty();

    @Default("PASS")
    String result();

    @Nullable
    String defectReason();

    @Nullable
    String disposition();

    @Nullable
    String inspectorName();

    LocalDateTime inspectTime();
}
