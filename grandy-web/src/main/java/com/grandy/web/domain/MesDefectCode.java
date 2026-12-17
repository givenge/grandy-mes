package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;
import org.springframework.lang.Nullable;

/**
 * 标准缺陷代码表对象 mes_defect_code
 */
@Entity
@Table(name = "mes_defect_code")
public interface MesDefectCode extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @Key
    String defectCode();

    String defectName();

    @Default("OTHER")
    String category();

    @Default("MEDIUM")
    String severity();

    @Nullable
    String solution();

    @Default("1")
    int status();

    @Default("0")
    @LogicalDeleted("2")
    int delFlag();
}
