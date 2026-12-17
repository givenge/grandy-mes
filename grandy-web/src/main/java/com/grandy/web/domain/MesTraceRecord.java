package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;
import org.springframework.lang.Nullable;

import java.time.LocalDateTime;

/**
 * 生产批次SN追溯表对象 mes_trace_record
 */
@Entity
@Table(name = "mes_trace_record")
public interface MesTraceRecord extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    String snCode();

    @Default("")
    String batchNo();

    @ManyToOne
    @JoinColumn(name = "material_id")
    MesMaterial material();

    @ManyToOne
    @JoinColumn(name = "work_order_id")
    MesWorkOrder workOrder();

    @Nullable
    @ManyToOne
    @JoinColumn(name = "process_id")
    MesProcess process();

    @Nullable
    @ManyToOne
    @JoinColumn(name = "workstation_id")
    MesWorkstation workstation();

    @Nullable
    @ManyToOne
    @JoinColumn(name = "equipment_id")
    MesEquipment equipment();

    @Nullable
    @ManyToOne
    @JoinColumn(name = "component_material_id")
    MesMaterial componentMaterial();

    @Nullable
    String componentBatchNo();

    @Nullable
    String operatorName();

    @Default("PASS")
    String qcResult();

    LocalDateTime traceTime();
}
