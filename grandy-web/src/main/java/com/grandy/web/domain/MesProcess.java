package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;
import org.springframework.lang.Nullable;

import java.math.BigDecimal;

/**
 * 标准工序表对象 mes_process
 */
@Entity
@Table(name = "mes_process")
public interface MesProcess extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @Key
    String processCode();

    String processName();

    @Nullable
    String processType();

    @Default("0")
    BigDecimal standardTime();

    @Nullable
    String sopTitle();

    @Nullable
    String sopUrl();

    @Nullable
    String sopContent();

    @Default("1")
    int status();

    @Default("0")
    @LogicalDeleted("2")
    int delFlag();
}
