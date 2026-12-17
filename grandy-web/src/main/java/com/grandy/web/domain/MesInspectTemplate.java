package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;
import org.springframework.lang.Nullable;

import java.util.List;

/**
 * 检验方案模板表对象 mes_inspect_template
 */
@Entity
@Table(name = "mes_inspect_template")
public interface MesInspectTemplate extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @Key
    String templateCode();

    String templateName();

    @Nullable
    @ManyToOne
    @JoinColumn(name = "material_id")
    MesMaterial material();

    @Default("IPQC")
    String inspectType();

    @Default("V1")
    String version();

    @Default("1")
    int status();

    @Default("0")
    @LogicalDeleted("2")
    int delFlag();

    @OneToMany(mappedBy = "template")
    List<MesInspectTemplateItem> items();
}
