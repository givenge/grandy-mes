package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;
import org.springframework.lang.Nullable;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 不良品返工与CAPA单表对象 mes_rework_order
 */
@Entity
@Table(name = "mes_rework_order")
public interface MesReworkOrder extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @Key
    String reworkNo();

    @Nullable
    @ManyToOne
    @JoinColumn(name = "quality_record_id")
    MesQualityRecord qualityRecord();

    @ManyToOne
    @JoinColumn(name = "work_order_id")
    MesWorkOrder workOrder();

    @ManyToOne
    @JoinColumn(name = "material_id")
    MesMaterial material();

    @Nullable
    String defectCode();

    @Default("0")
    BigDecimal reworkQty();

    @Default("0")
    BigDecimal completedQty();

    @Default("0")
    BigDecimal scrapQty();

    @Nullable
    String rootCause();

    @Nullable
    String correctiveAction();

    @Nullable
    String ownerName();

    @Default("OPEN")
    String status();

    @Nullable
    LocalDateTime planFinishTime();

    @Nullable
    LocalDateTime actualFinishTime();
}
