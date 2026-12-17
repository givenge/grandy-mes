-- ============================================================================
-- Grandy MES v2.2 (Sprint 2.2): 工位排产派工 & 工序防错/电子SOP
-- ============================================================================

-- 1. 扩展标准工序表：支持电子作业指导书（SOP）
ALTER TABLE mes_process
    ADD COLUMN sop_title   varchar(128) default '' null comment '电子SOP标题' after standard_time,
    ADD COLUMN sop_url     varchar(500) default '' null comment '电子SOP附件链接(PDF/图片)' after sop_title,
    ADD COLUMN sop_content text                    null comment '电子作业指导书正文(Markdown)' after sop_url;

-- 2. 工位排产与派工任务表
CREATE TABLE IF NOT EXISTS mes_dispatch_task
(
    id                bigint auto_increment comment '派工任务ID' primary key,
    task_no           varchar(64)                     not null comment '派工单号',
    work_order_id     bigint                          not null comment '生产工单ID',
    process_id        bigint                          not null comment '工序ID',
    workshop_id       bigint                          null comment '车间ID',
    workstation_id    bigint                          null comment '工位ID',
    equipment_id      bigint                          null comment '设备ID',
    shift_name        varchar(32)    default '白班'    not null comment '班次（白班/中班/夜班）',
    operator_name     varchar(64)    default ''       null comment '派工操作员',
    plan_qty          decimal(14, 2) default 0.00     not null comment '派工计划量',
    completed_qty     decimal(14, 2) default 0.00     not null comment '已完成量',
    plan_start_time   datetime                        not null comment '计划开始时间',
    plan_end_time     datetime                        not null comment '计划结束时间',
    actual_start_time datetime                        null comment '实际开始时间',
    actual_end_time   datetime                        null comment '实际结束时间',
    priority          int            default 5        not null comment '优先级（1-9，数字越大越优先）',
    status            varchar(32)    default 'PENDING' not null comment '状态（PENDING待开工 IN_PROGRESS执行中 PAUSED暂停 COMPLETED已完工）',
    create_by         int                             null comment '创建者',
    create_time       datetime                        null comment '创建时间',
    update_by         int                             null comment '更新者',
    update_time       datetime                        null comment '更新时间',
    remark            varchar(500)   default ''       null comment '备注',
    constraint uk_mes_dispatch_task_no unique (task_no),
    index idx_mes_dispatch_order (work_order_id),
    index idx_mes_dispatch_station (workstation_id),
    index idx_mes_dispatch_time (plan_start_time, plan_end_time)
)
    comment '工位排产与派工任务表' row_format = DYNAMIC;

-- 3. 新增菜单：生产执行 -> 排产与派工
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '排产与派工', p.id, 3, 'mes/dispatch', 'mes/dispatch/index', 1, 0, 'C', '0', '1', 'mes:dispatch:list', 'Calendar'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '生产执行' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'mes/dispatch');

-- 授权给 admin 角色
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id
FROM sys_role r
JOIN sys_menu m ON m.path = 'mes/dispatch'
WHERE r.role_key = 'admin' AND r.status = 1 AND r.del_flag = 0;

-- 4. 演示数据：为标准工序补充电子 SOP
UPDATE mes_process
SET sop_title   = 'SOP-OP10 壳体精密CNC加工指导书',
    sop_content = '### 作业要点\n1. 开机前检查主轴冷却液液位与刀具磨损记录。\n2. 装夹铝压铸壳体，确认定位销完全贴合无虚位。\n3. 首件完成后使用三坐标抽检安装孔位公差（**±0.02mm**）。'
WHERE process_code = 'OP-10';

UPDATE mes_process
SET sop_title   = 'SOP-OP20 主控板SMT贴片与回流焊规范',
    sop_content = '### 作业要点\n1. 操作员佩戴防静电手环，接地电阻 **< 1MΩ**。\n2. 核对锡膏回温时间（≥4h）及钢网张力。\n3. 回流焊炉温曲线抽检通过后方可批量过炉，**AOI 必检放行**。'
WHERE process_code = 'OP-20';

UPDATE mes_process
SET sop_title   = 'SOP-OP30 智能电控箱总装作业指导书',
    sop_content = '### 作业要点\n1. 按 BOM 核对主控 PCB、温压传感器及线束批次并扫码绑定 SN。\n2. M4 锁附螺丝使用定扭电批（**1.8 ± 0.1 N·m**），防漏打、防滑牙。\n3. RS485 通讯端子压接后执行轻拉测试，确认无虚焊松动。'
WHERE process_code = 'OP-30';

UPDATE mes_process
SET sop_title   = 'SOP-OP40 整机通电与通讯老化测试规范',
    sop_content = '### 作业要点\n1. 接入 DC24V 稳压电源，检查空载电流在 **120~180mA** 范围内。\n2. 运行 RS485 连续轮询 30 分钟，丢包率须为 **0%**。\n3. 必检工序：测试合格后需录入质检记录方可流入包装。'
WHERE process_code = 'OP-40';

UPDATE mes_process
SET sop_title   = 'SOP-OP50 成品终检与防震包装规范',
    sop_content = '### 作业要点\n1. 核对铭牌 SN、合格证与工单批次一致。\n2. 检查外观无划伤、阳极氧化无明显色差。\n3. 装入防静电袋与珍珠棉内衬，封箱并粘贴外箱条码。'
WHERE process_code = 'OP-50';

-- 5. 演示数据：工位排产与派工任务（含进行中、待开工、已完工与延期预警样本）
INSERT IGNORE INTO mes_dispatch_task
    (task_no, work_order_id, process_id, workshop_id, workstation_id, equipment_id, shift_name, operator_name, plan_qty, completed_qty, plan_start_time, plan_end_time, actual_start_time, actual_end_time, priority, status, remark)
SELECT 'DP20261217001', o.id, p.id, w.id, s.id, e.id, '白班', '陈涛', 150, 92, '2026-12-17 08:00:00', '2026-12-17 16:00:00', '2026-12-17 08:15:00', NULL, 8, 'IN_PROGRESS', '急单总装派工'
FROM mes_work_order o, mes_process p, mes_workshop w, mes_workstation s, mes_equipment e
WHERE o.order_no = 'WO20261217002' AND p.process_code = 'OP-30' AND w.workshop_code = 'WS-01' AND s.station_code = 'ST-ASM-01' AND e.equipment_code = 'EQ-ASM-001';

INSERT IGNORE INTO mes_dispatch_task
    (task_no, work_order_id, process_id, workshop_id, workstation_id, equipment_id, shift_name, operator_name, plan_qty, completed_qty, plan_start_time, plan_end_time, actual_start_time, actual_end_time, priority, status, remark)
SELECT 'DP20261217002', o.id, p.id, w.id, s.id, e.id, '白班', '刘芳', 150, 60, '2026-12-17 09:00:00', '2026-12-17 13:00:00', '2026-12-17 09:30:00', NULL, 9, 'IN_PROGRESS', '老化测试任务（已超计划结束时间，触发延期预警）'
FROM mes_work_order o, mes_process p, mes_workshop w, mes_workstation s, mes_equipment e
WHERE o.order_no = 'WO20261217002' AND p.process_code = 'OP-50' AND w.workshop_code = 'WS-01' AND s.station_code = 'ST-TST-01' AND e.equipment_code = 'EQ-TST-001';

INSERT IGNORE INTO mes_dispatch_task
    (task_no, work_order_id, process_id, workshop_id, workstation_id, equipment_id, shift_name, operator_name, plan_qty, completed_qty, plan_start_time, plan_end_time, actual_start_time, actual_end_time, priority, status, remark)
SELECT 'DP20261217003', o.id, p.id, w.id, s.id, e.id, '白班', '张明', 80, 35, '2026-12-17 10:00:00', '2026-12-17 18:00:00', '2026-12-17 10:10:00', NULL, 6, 'IN_PROGRESS', 'GD-5000 伺服驱动总装'
FROM mes_work_order o, mes_process p, mes_workshop w, mes_workstation s, mes_equipment e
WHERE o.order_no = 'WO20261217003' AND p.process_code = 'OP-30' AND w.workshop_code = 'WS-01' AND s.station_code = 'ST-ASM-01' AND e.equipment_code = 'EQ-ASM-001';

INSERT IGNORE INTO mes_dispatch_task
    (task_no, work_order_id, process_id, workshop_id, workstation_id, equipment_id, shift_name, operator_name, plan_qty, completed_qty, plan_start_time, plan_end_time, actual_start_time, actual_end_time, priority, status, remark)
SELECT 'DP20261217004', o.id, p.id, w.id, s.id, e.id, '中班', '王磊', 120, 0, '2026-12-17 16:30:00', '2026-12-18 00:30:00', NULL, NULL, 5, 'PENDING', 'WO20261217004 预排总装任务'
FROM mes_work_order o, mes_process p, mes_workshop w, mes_workstation s, mes_equipment e
WHERE o.order_no = 'WO20261217004' AND p.process_code = 'OP-30' AND w.workshop_code = 'WS-01' AND s.station_code = 'ST-ASM-01' AND e.equipment_code = 'EQ-ASM-001';

INSERT IGNORE INTO mes_dispatch_task
    (task_no, work_order_id, process_id, workshop_id, workstation_id, equipment_id, shift_name, operator_name, plan_qty, completed_qty, plan_start_time, plan_end_time, actual_start_time, actual_end_time, priority, status, remark)
SELECT 'DP20261216001', o.id, p.id, w.id, s.id, e.id, '白班', '陈涛', 200, 200, '2026-12-16 08:00:00', '2026-12-16 17:00:00', '2026-12-16 08:05:00', '2026-12-16 16:40:00', 7, 'COMPLETED', '已按期完工交付'
FROM mes_work_order o, mes_process p, mes_workshop w, mes_workstation s, mes_equipment e
WHERE o.order_no = 'WO20261217001' AND p.process_code = 'OP-30' AND w.workshop_code = 'WS-01' AND s.station_code = 'ST-ASM-01' AND e.equipment_code = 'EQ-ASM-001';
