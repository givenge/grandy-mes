package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;
import org.springframework.lang.Nullable;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 生产工单表对象 mes_work_order
 */
@Entity
@Table(name = "mes_work_order")
public interface MesWorkOrder extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @Key
    String orderNo();

    @ManyToOne
    @JoinColumn(name = "material_id")
    MesMaterial material();

    @Nullable
    @ManyToOne
    @JoinColumn(name = "route_id")
    MesRoute route();

    @Nullable
    @ManyToOne
    @JoinColumn(name = "workshop_id")
    MesWorkshop workshop();

    BigDecimal planQty();

    @Default("0")
    BigDecimal completedQty();

    @Default("0")
    BigDecimal scrapQty();

    @Default("DRAFT")
    String status();

    @Default("2")
    int priority();

    @Nullable
    LocalDateTime planStartTime();

    @Nullable
    LocalDateTime planEndTime();

    @Nullable
    LocalDateTime actualStartTime();

    @Nullable
    LocalDateTime actualEndTime();

    @Default("0")
    @LogicalDeleted("2")
    int delFlag();
}
