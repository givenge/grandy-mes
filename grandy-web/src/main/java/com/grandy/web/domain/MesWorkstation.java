package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;
import org.springframework.lang.Nullable;

/**
 * 产线工位表对象 mes_workstation
 */
@Entity
@Table(name = "mes_workstation")
public interface MesWorkstation extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @Key
    String stationCode();

    String stationName();

    @ManyToOne
    @JoinColumn(name = "workshop_id")
    MesWorkshop workshop();

    @Nullable
    String stationType();

    @Default("1")
    int status();

    @Default("0")
    @LogicalDeleted("2")
    int delFlag();
}
