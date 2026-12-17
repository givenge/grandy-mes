package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;
import org.springframework.lang.Nullable;

import java.math.BigDecimal;

/**
 * 线边物料库存表对象 mes_inventory
 */
@Entity
@Table(name = "mes_inventory")
public interface MesInventory extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @ManyToOne
    @JoinColumn(name = "material_id")
    MesMaterial material();

    @Nullable
    @ManyToOne
    @JoinColumn(name = "workshop_id")
    MesWorkshop workshop();

    @Default("DEFAULT")
    String location();

    @Default("")
    String batchNo();

    @Default("0")
    BigDecimal qty();

    @Default("0")
    BigDecimal lockedQty();
}
