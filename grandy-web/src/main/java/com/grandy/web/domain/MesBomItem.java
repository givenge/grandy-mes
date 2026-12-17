package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;

import java.math.BigDecimal;

/**
 * 物料清单明细表对象 mes_bom_item
 */
@Entity
@Table(name = "mes_bom_item")
public interface MesBomItem extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @ManyToOne
    @OnDissociate(DissociateAction.DELETE)
    @JoinColumn(name = "bom_id")
    MesBom bom();

    @ManyToOne
    @JoinColumn(name = "child_material_id")
    MesMaterial childMaterial();

    BigDecimal quantity();

    @Default("0")
    BigDecimal lossRate();
}
