package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;

import java.util.List;

/**
 * 物料清单主表对象 mes_bom
 */
@Entity
@Table(name = "mes_bom")
public interface MesBom extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @Key
    String bomCode();

    @ManyToOne
    @JoinColumn(name = "material_id")
    MesMaterial material();

    @Default("V1")
    String version();

    @Column(name = "is_default")
    @Default("1")
    int defaultFlag();

    @Default("1")
    int status();

    @Default("0")
    @LogicalDeleted("2")
    int delFlag();

    @OneToMany(mappedBy = "bom")
    List<MesBomItem> items();
}
