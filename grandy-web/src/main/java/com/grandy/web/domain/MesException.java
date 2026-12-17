package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;
import org.springframework.lang.Nullable;

import java.time.LocalDateTime;

/**
 * 生产异常记录表对象 mes_exception
 */
@Entity
@Table(name = "mes_exception")
public interface MesException extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @Key
    String exceptionNo();

    String title();

    @Default("PROCESS")
    String exceptionType();

    @Default("MEDIUM")
    String severity();

    @Default("OPEN")
    String status();

    @Nullable
    @ManyToOne
    @JoinColumn(name = "work_order_id")
    MesWorkOrder workOrder();

    @Nullable
    @ManyToOne
    @JoinColumn(name = "workstation_id")
    MesWorkstation workstation();

    @Nullable
    @ManyToOne
    @JoinColumn(name = "equipment_id")
    MesEquipment equipment();

    @Nullable
    String description();

    @Nullable
    String reporterName();

    @Nullable
    String handlerName();

    @Nullable
    String handleResult();

    LocalDateTime occurTime();

    @Nullable
    LocalDateTime closeTime();
}
