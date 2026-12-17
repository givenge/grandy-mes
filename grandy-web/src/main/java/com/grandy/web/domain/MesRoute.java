package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;

import java.util.List;

/**
 * 工艺路线主表对象 mes_route
 */
@Entity
@Table(name = "mes_route")
public interface MesRoute extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @Key
    String routeCode();

    String routeName();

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

    @OneToMany(mappedBy = "route")
    List<MesRouteStep> steps();
}
