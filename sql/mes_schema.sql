-- ============================================================================
-- Grandy MES 通用制造执行系统数据库表结构与菜单种子数据
-- ============================================================================

-- 1. 物料/产品主数据
CREATE TABLE IF NOT EXISTS mes_material
(
    id            bigint auto_increment comment '物料ID' primary key,
    material_code varchar(64)                not null comment '物料编码',
    material_name varchar(128)               not null comment '物料名称',
    spec          varchar(255) default ''    null comment '规格型号',
    material_type varchar(32)  default 'RAW' not null comment '物料类型（RAW原料 SEMI半成品 FINISHED成品）',
    unit          varchar(32)  default 'PCS' not null comment '计量单位',
    safety_stock  decimal(18, 4) default 0   not null comment '安全库存',
    status        tinyint      default 1     not null comment '状态（1启用 0停用）',
    del_flag      tinyint      default 0     not null comment '删除标志（0存在 2删除）',
    create_by     int                        null comment '创建者',
    create_time   datetime                   null comment '创建时间',
    update_by     int                        null comment '更新者',
    update_time   datetime                   null comment '更新时间',
    remark        varchar(500) default ''    null comment '备注',
    constraint uk_mes_material_code unique (material_code)
)
    comment '物料主数据表' row_format = DYNAMIC;

-- 2. BOM 主表
CREATE TABLE IF NOT EXISTS mes_bom
(
    id          bigint auto_increment comment 'BOM ID' primary key,
    bom_code    varchar(64)               not null comment 'BOM编码',
    material_id bigint                    not null comment '产品物料ID',
    version     varchar(32) default 'V1'  not null comment '版本号',
    is_default  tinyint(1)  default 1     not null comment '是否默认版本（1是 0否）',
    status      tinyint     default 1     not null comment '状态（1启用 0停用）',
    del_flag    tinyint     default 0     not null comment '删除标志（0存在 2删除）',
    create_by   int                       null comment '创建者',
    create_time datetime                  null comment '创建时间',
    update_by   int                       null comment '更新者',
    update_time datetime                  null comment '更新时间',
    remark      varchar(500) default ''   null comment '备注',
    constraint uk_mes_bom_code unique (bom_code),
    index idx_mes_bom_material (material_id)
)
    comment '物料清单主表' row_format = DYNAMIC;

-- 3. BOM 明细表
CREATE TABLE IF NOT EXISTS mes_bom_item
(
    id                bigint auto_increment comment 'BOM明细ID' primary key,
    bom_id            bigint                   not null comment 'BOM主表ID',
    child_material_id bigint                   not null comment '子物料ID',
    quantity          decimal(18, 4)           not null comment '单耗数量',
    loss_rate         decimal(8, 4) default 0  not null comment '损耗率（%）',
    create_by         int                      null comment '创建者',
    create_time       datetime                 null comment '创建时间',
    update_by         int                      null comment '更新者',
    update_time       datetime                 null comment '更新时间',
    remark            varchar(500) default ''  null comment '备注',
    index idx_mes_bom_item_bom (bom_id),
    index idx_mes_bom_item_child (child_material_id)
)
    comment '物料清单明细表' row_format = DYNAMIC;

-- 4. 车间表
CREATE TABLE IF NOT EXISTS mes_workshop
(
    id            bigint auto_increment comment '车间ID' primary key,
    workshop_code varchar(64)              not null comment '车间编码',
    workshop_name varchar(128)             not null comment '车间名称',
    manager_name  varchar(64)  default ''  null comment '负责人',
    location      varchar(255) default ''  null comment '位置',
    status        tinyint      default 1   not null comment '状态（1启用 0停用）',
    del_flag      tinyint      default 0   not null comment '删除标志（0存在 2删除）',
    create_by     int                      null comment '创建者',
    create_time   datetime                 null comment '创建时间',
    update_by     int                      null comment '更新者',
    update_time   datetime                 null comment '更新时间',
    remark        varchar(500) default ''  null comment '备注',
    constraint uk_mes_workshop_code unique (workshop_code)
)
    comment '生产车间表' row_format = DYNAMIC;

-- 5. 产线/工位表
CREATE TABLE IF NOT EXISTS mes_workstation
(
    id               bigint auto_increment comment '工位ID' primary key,
    station_code     varchar(64)              not null comment '工位编码',
    station_name     varchar(128)             not null comment '工位名称',
    workshop_id      bigint                   not null comment '所属车间ID',
    station_type     varchar(64)  default ''  null comment '工位类型',
    status           tinyint      default 1   not null comment '状态（1启用 0停用）',
    del_flag         tinyint      default 0   not null comment '删除标志（0存在 2删除）',
    create_by        int                      null comment '创建者',
    create_time      datetime                 null comment '创建时间',
    update_by        int                      null comment '更新者',
    update_time      datetime                 null comment '更新时间',
    remark           varchar(500) default ''  null comment '备注',
    constraint uk_mes_workstation_code unique (station_code),
    index idx_mes_workstation_workshop (workshop_id)
)
    comment '产线工位表' row_format = DYNAMIC;

-- 6. 标准工序表
CREATE TABLE IF NOT EXISTS mes_process
(
    id            bigint auto_increment comment '工序ID' primary key,
    process_code  varchar(64)              not null comment '工序编码',
    process_name  varchar(128)             not null comment '工序名称',
    process_type  varchar(64)  default ''  null comment '工序类型',
    standard_time decimal(10, 2) default 0 not null comment '标准工时（分钟）',
    status        tinyint      default 1   not null comment '状态（1启用 0停用）',
    del_flag      tinyint      default 0   not null comment '删除标志（0存在 2删除）',
    create_by     int                      null comment '创建者',
    create_time   datetime                 null comment '创建时间',
    update_by     int                      null comment '更新者',
    update_time   datetime                 null comment '更新时间',
    remark        varchar(500) default ''  null comment '备注',
    constraint uk_mes_process_code unique (process_code)
)
    comment '标准工序表' row_format = DYNAMIC;

-- 7. 工艺路线主表
CREATE TABLE IF NOT EXISTS mes_route
(
    id          bigint auto_increment comment '工艺路线ID' primary key,
    route_code  varchar(64)               not null comment '工艺路线编码',
    route_name  varchar(128)              not null comment '工艺路线名称',
    material_id bigint                    not null comment '关联产品物料ID',
    version     varchar(32) default 'V1'  not null comment '版本号',
    is_default  tinyint(1)  default 1     not null comment '是否默认路线（1是 0否）',
    status      tinyint     default 1     not null comment '状态（1启用 0停用）',
    del_flag    tinyint     default 0     not null comment '删除标志（0存在 2删除）',
    create_by   int                       null comment '创建者',
    create_time datetime                  null comment '创建时间',
    update_by   int                       null comment '更新者',
    update_time datetime                  null comment '更新时间',
    remark      varchar(500) default ''   null comment '备注',
    constraint uk_mes_route_code unique (route_code),
    index idx_mes_route_material (material_id)
)
    comment '工艺路线主表' row_format = DYNAMIC;

-- 8. 工艺路线工序步骤表
CREATE TABLE IF NOT EXISTS mes_route_step
(
    id             bigint auto_increment comment '工艺步骤ID' primary key,
    route_id       bigint                   not null comment '工艺路线ID',
    process_id     bigint                   not null comment '工序ID',
    step_order     int                      not null comment '工序顺序',
    standard_time  decimal(10, 2) default 0 not null comment '标准工时（分钟）',
    is_check_point tinyint(1)     default 0 not null comment '是否质检点（1是 0否）',
    create_by      int                      null comment '创建者',
    create_time    datetime                 null comment '创建时间',
    update_by      int                      null comment '更新者',
    update_time    datetime                 null comment '更新时间',
    remark         varchar(500) default ''  null comment '备注',
    index idx_mes_route_step_route (route_id),
    index idx_mes_route_step_process (process_id)
)
    comment '工艺路线工序步骤表' row_format = DYNAMIC;

-- 9. 生产工单表
CREATE TABLE IF NOT EXISTS mes_work_order
(
    id                bigint auto_increment comment '工单ID' primary key,
    order_no          varchar(64)                  not null comment '工单编号',
    material_id       bigint                       not null comment '产品物料ID',
    route_id          bigint                       null comment '工艺路线ID',
    workshop_id       bigint                       null comment '生产车间ID',
    plan_qty          decimal(18, 4)               not null comment '计划数量',
    completed_qty     decimal(18, 4) default 0     not null comment '已完工数量',
    scrap_qty         decimal(18, 4) default 0     not null comment '报废数量',
    status            varchar(32) default 'DRAFT'  not null comment '工单状态（DRAFT草稿 RELEASED已下达 IN_PROGRESS生产中 COMPLETED已完工 CLOSED已关闭）',
    priority          int         default 2        not null comment '优先级（1高 2中 3低）',
    plan_start_time   datetime                     null comment '计划开始时间',
    plan_end_time     datetime                     null comment '计划结束时间',
    actual_start_time datetime                     null comment '实际开始时间',
    actual_end_time   datetime                     null comment '实际结束时间',
    del_flag          tinyint     default 0        not null comment '删除标志（0存在 2删除）',
    create_by         int                          null comment '创建者',
    create_time       datetime                     null comment '创建时间',
    update_by         int                          null comment '更新者',
    update_time       datetime                     null comment '更新时间',
    remark            varchar(500) default ''      null comment '备注',
    constraint uk_mes_work_order_no unique (order_no),
    index idx_mes_work_order_material (material_id),
    index idx_mes_work_order_status (status),
    index idx_mes_work_order_workshop (workshop_id)
)
    comment '生产工单表' row_format = DYNAMIC;

-- 10. 工序报工表
CREATE TABLE IF NOT EXISTS mes_work_report
(
    id              bigint auto_increment comment '报工ID' primary key,
    report_no       varchar(64)                not null comment '报工单号',
    work_order_id   bigint                     not null comment '生产工单ID',
    process_id      bigint                     null comment '工序ID',
    workstation_id  bigint                     null comment '工位ID',
    operator_name   varchar(64)  default ''    null comment '操作员',
    qualified_qty   decimal(18, 4) default 0   not null comment '合格数量',
    unqualified_qty decimal(18, 4) default 0   not null comment '不良数量',
    work_hours      decimal(10, 2) default 0   not null comment '工时（小时）',
    batch_no        varchar(64)  default ''    null comment '生产批次号',
    report_time     datetime                   not null comment '报工时间',
    create_by       int                        null comment '创建者',
    create_time     datetime                   null comment '创建时间',
    update_by       int                        null comment '更新者',
    update_time     datetime                   null comment '更新时间',
    remark          varchar(500) default ''    null comment '备注',
    constraint uk_mes_work_report_no unique (report_no),
    index idx_mes_work_report_order (work_order_id),
    index idx_mes_work_report_time (report_time)
)
    comment '工序报工表' row_format = DYNAMIC;

-- 11. 质检记录表
CREATE TABLE IF NOT EXISTS mes_quality_record
(
    id              bigint auto_increment comment '质检ID' primary key,
    record_no       varchar(64)                  not null comment '质检单号',
    work_order_id   bigint                       not null comment '生产工单ID',
    work_report_id  bigint                       null comment '关联报工ID',
    inspect_type    varchar(32) default 'IPQC'   not null comment '检验类型（IQC来料 IPQC过程 FQC成品）',
    sample_qty      decimal(18, 4) default 0     not null comment '抽检数量',
    qualified_qty   decimal(18, 4) default 0     not null comment '合格数量',
    unqualified_qty decimal(18, 4) default 0     not null comment '不良数量',
    result          varchar(32) default 'PASS'   not null comment '检验结果（PASS合格 FAIL不合格）',
    defect_reason   varchar(500) default ''      null comment '不良原因',
    disposition     varchar(500) default ''      null comment '处置措施',
    inspector_name  varchar(64)  default ''      null comment '质检员',
    inspect_time    datetime                     not null comment '检验时间',
    create_by       int                          null comment '创建者',
    create_time     datetime                     null comment '创建时间',
    update_by       int                          null comment '更新者',
    update_time     datetime                     null comment '更新时间',
    remark          varchar(500) default ''      null comment '备注',
    constraint uk_mes_quality_record_no unique (record_no),
    index idx_mes_quality_order (work_order_id),
    index idx_mes_quality_result (result)
)
    comment '质检记录表' row_format = DYNAMIC;

-- 12. 生产异常/安灯表
CREATE TABLE IF NOT EXISTS mes_exception
(
    id             bigint auto_increment comment '异常ID' primary key,
    exception_no   varchar(64)                    not null comment '异常编号',
    title          varchar(200)                   not null comment '异常标题',
    exception_type varchar(32) default 'PROCESS'  not null comment '异常类型（EQUIPMENT设备 MATERIAL物料 QUALITY质量 PROCESS工艺）',
    severity       varchar(32) default 'MEDIUM'   not null comment '严重等级（LOW低 MEDIUM中 HIGH高 CRITICAL紧急）',
    status         varchar(32) default 'OPEN'     not null comment '处理状态（OPEN待处理 HANDLING处理中 CLOSED已关闭）',
    work_order_id  bigint                         null comment '关联工单ID',
    workstation_id bigint                         null comment '关联工位ID',
    equipment_id   bigint                         null comment '关联设备ID',
    description    text                           null comment '异常描述',
    reporter_name  varchar(64)  default ''        null comment '上报人',
    handler_name   varchar(64)  default ''        null comment '处理人',
    handle_result  varchar(1000) default ''       null comment '处理结论',
    occur_time     datetime                       not null comment '发生时间',
    close_time     datetime                       null comment '关闭时间',
    create_by      int                            null comment '创建者',
    create_time    datetime                       null comment '创建时间',
    update_by      int                            null comment '更新者',
    update_time    datetime                       null comment '更新时间',
    remark         varchar(500) default ''        null comment '备注',
    constraint uk_mes_exception_no unique (exception_no),
    index idx_mes_exception_status (status),
    index idx_mes_exception_order (work_order_id)
)
    comment '生产异常记录表' row_format = DYNAMIC;

-- 13. 设备台账表
CREATE TABLE IF NOT EXISTS mes_equipment
(
    id                   bigint auto_increment comment '设备ID' primary key,
    equipment_code       varchar(64)                 not null comment '设备编码',
    equipment_name       varchar(128)                not null comment '设备名称',
    model                varchar(128) default ''     null comment '设备型号',
    workstation_id       bigint                      null comment '所属工位ID',
    status               varchar(32) default 'IDLE'  not null comment '设备状态（RUNNING运行 IDLE空闲 MAINTENANCE维保 FAULT故障）',
    owner_name           varchar(64)  default ''     null comment '设备责任人',
    last_inspection_time datetime                    null comment '最近点检时间',
    del_flag             tinyint     default 0       not null comment '删除标志（0存在 2删除）',
    create_by            int                         null comment '创建者',
    create_time          datetime                    null comment '创建时间',
    update_by            int                         null comment '更新者',
    update_time          datetime                    null comment '更新时间',
    remark               varchar(500) default ''     null comment '备注',
    constraint uk_mes_equipment_code unique (equipment_code),
    index idx_mes_equipment_station (workstation_id),
    index idx_mes_equipment_status (status)
)
    comment '设备台账表' row_format = DYNAMIC;

-- 14. 设备点检与报修记录表
CREATE TABLE IF NOT EXISTS mes_equipment_log
(
    id           bigint auto_increment comment '设备记录ID' primary key,
    equipment_id bigint                         not null comment '设备ID',
    log_type     varchar(32) default 'INSPECTION' not null comment '记录类型（INSPECTION点检 REPAIR报修）',
    status       varchar(32) default 'OPEN'     not null comment '状态（OPEN待处理 DONE已完成）',
    content      varchar(1000)                  not null comment '点检内容或故障描述',
    result       varchar(500) default ''        null comment '点检结果或维修记录',
    operator_name varchar(64) default ''        null comment '执行人',
    log_time     datetime                       not null comment '记录时间',
    create_by    int                            null comment '创建者',
    create_time  datetime                       null comment '创建时间',
    update_by    int                            null comment '更新者',
    update_time  datetime                       null comment '更新时间',
    remark       varchar(500) default ''        null comment '备注',
    index idx_mes_equipment_log_eq (equipment_id),
    index idx_mes_equipment_log_type (log_type)
)
    comment '设备点检与报修记录表' row_format = DYNAMIC;

-- 15. 线边库存表
CREATE TABLE IF NOT EXISTS mes_inventory
(
    id           bigint auto_increment comment '库存ID' primary key,
    material_id  bigint                     not null comment '物料ID',
    workshop_id  bigint                     null comment '所属车间ID',
    location     varchar(64)  default 'DEFAULT' not null comment '库位编码',
    batch_no     varchar(64)  default ''    not null comment '批次号',
    qty          decimal(18, 4) default 0   not null comment '当前库存数量',
    locked_qty   decimal(18, 4) default 0   not null comment '锁定数量',
    create_by    int                        null comment '创建者',
    create_time  datetime                   null comment '创建时间',
    update_by    int                        null comment '更新者',
    update_time  datetime                   null comment '更新时间',
    remark       varchar(500) default ''    null comment '备注',
    constraint uk_mes_inventory_key unique (material_id, location, batch_no),
    index idx_mes_inventory_workshop (workshop_id)
)
    comment '线边物料库存表' row_format = DYNAMIC;

-- 16. 线边库存出入库流水表
CREATE TABLE IF NOT EXISTS mes_inventory_txn
(
    id            bigint auto_increment comment '流水ID' primary key,
    txn_no        varchar(64)                 not null comment '流水单号',
    txn_type      varchar(32)                 not null comment '流水类型（ISSUE领料 RETURN退料 INBOUND入库 ADJUST盘点）',
    material_id   bigint                      not null comment '物料ID',
    workshop_id   bigint                      null comment '车间ID',
    work_order_id bigint                      null comment '关联工单ID',
    location      varchar(64)  default 'DEFAULT' not null comment '库位编码',
    batch_no      varchar(64)  default ''     not null comment '批次号',
    change_qty    decimal(18, 4)              not null comment '变动数量（正入负出）',
    balance_qty   decimal(18, 4) default 0    not null comment '变动后结余数量',
    operator_name varchar(64)  default ''     null comment '操作人',
    txn_time      datetime                    not null comment '发生时间',
    create_by     int                         null comment '创建者',
    create_time   datetime                    null comment '创建时间',
    update_by     int                         null comment '更新者',
    update_time   datetime                    null comment '更新时间',
    remark        varchar(500) default ''     null comment '备注',
    constraint uk_mes_inventory_txn_no unique (txn_no),
    index idx_mes_inventory_txn_material (material_id),
    index idx_mes_inventory_txn_order (work_order_id)
)
    comment '线边库存流水表' row_format = DYNAMIC;

-- ============================================================================
-- MES 菜单与按钮权限种子数据
-- ============================================================================

INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT 'AI 智能助手', 0, 1, 'mes/agent', 'mes/agent/index', 1, 0, 'C', '0', '1', 'mes:agent:chat', 'ChatDotRound'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'mes/agent');

INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '基础主数据', 0, 2, '', '', 1, 0, 'M', '0', '1', '', 'Grid'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id = 0 AND menu_name = '基础主数据');

INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '生产执行', 0, 3, '', '', 1, 0, 'M', '0', '1', '', 'Operation'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id = 0 AND menu_name = '生产执行');

INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '质量与异常', 0, 4, '', '', 1, 0, 'M', '0', '1', '', 'Warning'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id = 0 AND menu_name = '质量与异常');

INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '设备与库存', 0, 5, '', '', 1, 0, 'M', '0', '1', '', 'Box'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id = 0 AND menu_name = '设备与库存');

-- 基础主数据子菜单
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '物料管理', p.id, 1, 'mes/material', 'mes/material/index', 1, 0, 'C', '0', '1', 'mes:material:list', 'Goods'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '基础主数据' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'mes/material');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT 'BOM 清单', p.id, 2, 'mes/bom', 'mes/bom/index', 1, 0, 'C', '0', '1', 'mes:bom:list', 'Files'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '基础主数据' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'mes/bom');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '车间与工位', p.id, 3, 'mes/workshop', 'mes/workshop/index', 1, 0, 'C', '0', '1', 'mes:workshop:list', 'OfficeBuilding'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '基础主数据' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'mes/workshop');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '工序与工艺路线', p.id, 4, 'mes/route', 'mes/route/index', 1, 0, 'C', '0', '1', 'mes:route:list', 'Share'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '基础主数据' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'mes/route');

-- 生产执行子菜单
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '生产工单', p.id, 1, 'mes/workOrder', 'mes/workOrder/index', 1, 0, 'C', '0', '1', 'mes:workOrder:list', 'Tickets'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '生产执行' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'mes/workOrder');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '工序报工', p.id, 2, 'mes/workReport', 'mes/workReport/index', 1, 0, 'C', '0', '1', 'mes:workReport:list', 'Finished'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '生产执行' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'mes/workReport');

-- 质量与异常子菜单
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '质检记录', p.id, 1, 'mes/quality', 'mes/quality/index', 1, 0, 'C', '0', '1', 'mes:quality:list', 'Checked'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '质量与异常' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'mes/quality');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '生产异常', p.id, 2, 'mes/exception', 'mes/exception/index', 1, 0, 'C', '0', '1', 'mes:exception:list', 'Bell'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '质量与异常' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'mes/exception');

-- 设备与库存子菜单
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '设备运维', p.id, 1, 'mes/equipment', 'mes/equipment/index', 1, 0, 'C', '0', '1', 'mes:equipment:list', 'Cpu'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '设备与库存' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'mes/equipment');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '线边库存', p.id, 2, 'mes/inventory', 'mes/inventory/index', 1, 0, 'C', '0', '1', 'mes:inventory:list', 'TakeawayBox'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '设备与库存' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'mes/inventory');

-- Agent 受控操作按钮权限
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '执行受控操作', p.id, 1, '', '', 1, 0, 'F', '0', '1', 'mes:agent:action', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/agent' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:agent:action');

-- 授权给 admin 角色
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id
FROM sys_role r
JOIN sys_menu m ON m.path LIKE 'mes/%'
              OR (m.parent_id = 0 AND m.menu_name IN ('基础主数据', '生产执行', '质量与异常', '设备与库存'))
              OR m.perms LIKE 'mes:%'
WHERE r.role_key = 'admin' AND r.status = 1 AND r.del_flag = 0;
