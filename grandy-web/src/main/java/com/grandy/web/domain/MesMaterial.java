package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;
import org.springframework.lang.Nullable;

import java.math.BigDecimal;

/**
 * 物料主数据表对象 mes_material
 */
@Entity
@Table(name = "mes_material")
public interface MesMaterial extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @Key
    String materialCode();

    String materialName();

    @Nullable
    String spec();

    @Default("RAW")
    String materialType();

    @Default("PCS")
    String unit();

    @Default("0")
    BigDecimal safetyStock();

    @Default("1")
    int status();

    @Default("0")
    @LogicalDeleted("2")
    int delFlag();
}
