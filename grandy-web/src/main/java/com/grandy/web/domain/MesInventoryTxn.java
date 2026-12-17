package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;
import org.springframework.lang.Nullable;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 线边库存流水表对象 mes_inventory_txn
 */
@Entity
@Table(name = "mes_inventory_txn")
public interface MesInventoryTxn extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @Key
    String txnNo();

    String txnType();

    @ManyToOne
    @JoinColumn(name = "material_id")
    MesMaterial material();

    @Nullable
    @ManyToOne
    @JoinColumn(name = "workshop_id")
    MesWorkshop workshop();

    @Nullable
    @ManyToOne
    @JoinColumn(name = "work_order_id")
    MesWorkOrder workOrder();

    @Default("DEFAULT")
    String location();

    @Default("")
    String batchNo();

    BigDecimal changeQty();

    @Default("0")
    BigDecimal balanceQty();

    @Nullable
    String operatorName();

    LocalDateTime txnTime();
}
