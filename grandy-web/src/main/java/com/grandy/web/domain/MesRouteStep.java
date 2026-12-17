package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;

import java.math.BigDecimal;

/**
 * 工艺路线工序步骤表对象 mes_route_step
 */
@Entity
@Table(name = "mes_route_step")
public interface MesRouteStep extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @ManyToOne
    @OnDissociate(DissociateAction.DELETE)
    @JoinColumn(name = "route_id")
    MesRoute route();

    @ManyToOne
    @JoinColumn(name = "process_id")
    MesProcess process();

    int stepOrder();

    @Default("0")
    BigDecimal standardTime();

    @Column(name = "is_check_point")
    @Default("0")
    int checkPoint();
}
