-- ============================================================================
-- Grandy MES v2 (Sprint 2.1): 标准缺陷代码库 & 批次/SN 正反向追溯
-- ============================================================================

-- 1. 标准缺陷代码库
CREATE TABLE IF NOT EXISTS mes_defect_code
(
    id          bigint auto_increment comment '缺陷代码ID' primary key,
    defect_code varchar(64)                  not null comment '缺陷编码',
    defect_name varchar(128)                 not null comment '缺陷名称',
    category    varchar(64)  default 'OTHER' not null comment '缺陷分类（APPEARANCE外观 FUNCTION功能 DIMENSION尺寸 MATERIAL来料 ASSEMBLY装配 OTHER其它）',
    severity    varchar(32)  default 'MEDIUM' not null comment '默认等级（LOW低 MEDIUM中 HIGH高 CRITICAL紧急）',
    solution    varchar(500) default ''      null comment '标准处置建议',
    status      tinyint      default 1       not null comment '状态（1启用 0停用）',
    del_flag    tinyint      default 0       not null comment '删除标志（0存在 2删除）',
    create_by   int                          null comment '创建者',
    create_time datetime                     null comment '创建时间',
    update_by   int                          null comment '更新者',
    update_time datetime                     null comment '更新时间',
    remark      varchar(500) default ''      null comment '备注',
    constraint uk_mes_defect_code unique (defect_code),
    index idx_mes_defect_category (category)
)
    comment '标准缺陷代码表' row_format = DYNAMIC;

-- 2. 生产批次/SN 追溯记录表
CREATE TABLE IF NOT EXISTS mes_trace_record
(
    id                    bigint auto_increment comment '追溯记录ID' primary key,
    sn_code               varchar(64)                not null comment '产品序列号/条码SN',
    batch_no              varchar(64)  default ''    not null comment '生产批次号',
    material_id           bigint                     not null comment '产品物料ID',
    work_order_id         bigint                     not null comment '生产工单ID',
    process_id            bigint                     null comment '工序ID',
    workstation_id        bigint                     null comment '工位ID',
    equipment_id          bigint                     null comment '设备ID',
    component_material_id bigint                     null comment '关键子件/原料ID',
    component_batch_no    varchar(64)  default ''    null comment '关键子件/领料批次号',
    operator_name         varchar(64)  default ''    null comment '操作员',
    qc_result             varchar(32)  default 'PASS' not null comment '质检判定（PASS合格 FAIL不合格）',
    trace_time            datetime                   not null comment '采集时间',
    create_by             int                        null comment '创建者',
    create_time           datetime                   null comment '创建时间',
    update_by             int                        null comment '更新者',
    update_time           datetime                   null comment '更新时间',
    remark                varchar(500) default ''    null comment '备注',
    index idx_mes_trace_sn (sn_code),
    index idx_mes_trace_batch (batch_no),
    index idx_mes_trace_order (work_order_id),
    index idx_mes_trace_comp_batch (component_batch_no)
)
    comment '生产批次SN追溯表' row_format = DYNAMIC;

-- 新增菜单：质量与异常 -> 缺陷代码库、生产追溯
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '缺陷代码库', p.id, 3, 'mes/defectCode', 'mes/defectCode/index', 1, 0, 'C', '0', '1', 'mes:defect:list', 'CollectionTag'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '质量与异常' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'mes/defectCode');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '生产追溯', p.id, 4, 'mes/trace', 'mes/trace/index', 1, 0, 'C', '0', '1', 'mes:trace:list', 'Connection'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '质量与异常' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'mes/trace');

-- 授权给 admin 角色
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id
FROM sys_role r
JOIN sys_menu m ON m.path IN ('mes/defectCode', 'mes/trace')
WHERE r.role_key = 'admin' AND r.status = 1 AND r.del_flag = 0;

-- 演示数据：标准缺陷代码
INSERT IGNORE INTO mes_defect_code (defect_code, defect_name, category, severity, solution, status, del_flag) VALUES
('DEF-FUNC-001', 'RS485通讯端子虚焊/丢包', 'FUNCTION', 'HIGH', '返工补焊并加严通电通讯复检', 1, 0),
('DEF-APP-001', '壳体阳极氧化色差偏暗', 'APPEARANCE', 'LOW', '隔离退回供应商并更换合格批次', 1, 0),
('DEF-ASM-001', '锁附螺丝滑牙/扭矩不足', 'ASSEMBLY', 'MEDIUM', '停线校准锁螺丝机电磁阀并返修', 1, 0),
('DEF-DIM-001', '安装孔位公差超差(>0.02mm)', 'DIMENSION', 'HIGH', '隔离报废并复核CNC刀具磨损', 1, 0),
('DEF-MAT-001', '温压传感器零点漂移', 'MATERIAL', 'CRITICAL', '冻结同批次来料并通知IQC复检', 1, 0);

-- 演示数据：批次/SN 追溯链
INSERT INTO mes_trace_record (sn_code, batch_no, material_id, work_order_id, process_id, workstation_id, equipment_id, component_material_id, component_batch_no, operator_name, qc_result, trace_time, remark)
SELECT 'SN-GD3000-261217-0001', 'BATCH-261217-A', m.id, o.id, p.id, s.id, e.id, cm.id, 'LOT-261210', '陈涛', 'PASS', '2026-12-17 09:35:00', '主控箱装配绑定温压传感器'
FROM mes_material m, mes_work_order o, mes_process p, mes_workstation s, mes_equipment e, mes_material cm
WHERE m.material_code = 'MAT-FIN-001' AND o.order_no = 'WO20261217002' AND p.process_code = 'OP-30'
  AND s.station_code = 'ST-ASM-01' AND e.equipment_code = 'EQ-ASM-001' AND cm.material_code = 'MAT-RAW-004'
  AND NOT EXISTS (SELECT 1 FROM mes_trace_record t WHERE t.sn_code = 'SN-GD3000-261217-0001' AND t.component_batch_no = 'LOT-261210');

INSERT INTO mes_trace_record (sn_code, batch_no, material_id, work_order_id, process_id, workstation_id, equipment_id, component_material_id, component_batch_no, operator_name, qc_result, trace_time, remark)
SELECT 'SN-GD3000-261217-0001', 'BATCH-261217-A', m.id, o.id, p.id, s.id, e.id, cm.id, 'LOT-261205', '陈涛', 'PASS', '2026-12-17 09:42:00', '主控箱装配绑定主控PCB板'
FROM mes_material m, mes_work_order o, mes_process p, mes_workstation s, mes_equipment e, mes_material cm
WHERE m.material_code = 'MAT-FIN-001' AND o.order_no = 'WO20261217002' AND p.process_code = 'OP-30'
  AND s.station_code = 'ST-ASM-01' AND e.equipment_code = 'EQ-ASM-001' AND cm.material_code = 'MAT-RAW-002'
  AND NOT EXISTS (SELECT 1 FROM mes_trace_record t WHERE t.sn_code = 'SN-GD3000-261217-0001' AND t.component_batch_no = 'LOT-261205');

INSERT INTO mes_trace_record (sn_code, batch_no, material_id, work_order_id, process_id, workstation_id, equipment_id, component_material_id, component_batch_no, operator_name, qc_result, trace_time, remark)
SELECT 'SN-GD3000-261217-0002', 'BATCH-261217-B', m.id, o.id, p.id, s.id, e.id, cm.id, 'LOT-261210', '刘芳', 'FAIL', '2026-12-17 11:45:00', '老化测试检出RS485虚焊，关联传感器批次LOT-261210'
FROM mes_material m, mes_work_order o, mes_process p, mes_workstation s, mes_equipment e, mes_material cm
WHERE m.material_code = 'MAT-FIN-001' AND o.order_no = 'WO20261217002' AND p.process_code = 'OP-50'
  AND s.station_code = 'ST-TST-01' AND e.equipment_code = 'EQ-TST-001' AND cm.material_code = 'MAT-RAW-004'
  AND NOT EXISTS (SELECT 1 FROM mes_trace_record t WHERE t.sn_code = 'SN-GD3000-261217-0002' AND t.component_batch_no = 'LOT-261210');
