-- ============================================================================
-- Grandy MES v2.3 (Sprint 2.3): 设备 OEE 分析 + MQTT 采集 & 工位触控终端
-- ============================================================================

-- 1. 设备班次运行与 OEE 统计表
CREATE TABLE IF NOT EXISTS mes_equipment_oee
(
    id                bigint auto_increment comment 'OEE记录ID' primary key,
    equipment_id      bigint                          not null comment '设备ID',
    record_date       date                            not null comment '统计日期',
    shift_name        varchar(32)    default '白班'    not null comment '班次（白班/中班/夜班）',
    planned_minutes   int            default 480      not null comment '计划运行时间(分)',
    downtime_minutes  int            default 0        not null comment '非计划停机时间(分)',
    downtime_reason   varchar(64)    default ''       null comment '主要停机原因（FAULT故障 CHANGEOVER换型 MATERIAL待料 QUALITY品质 OTHER其他）',
    ideal_cycle_sec   decimal(10, 2) default 60.00    not null comment '理论节拍(秒/件)',
    total_output      int            default 0        not null comment '总产出数',
    good_output       int            default 0        not null comment '良品数',
    availability_rate decimal(6, 2)  default 0.00     not null comment '时间稼动率(%)',
    performance_rate  decimal(6, 2)  default 0.00     not null comment '性能稼动率(%)',
    quality_rate      decimal(6, 2)  default 0.00     not null comment '良品率(%)',
    oee_rate          decimal(6, 2)  default 0.00     not null comment '综合OEE(%)',
    source_type       varchar(16)    default 'MANUAL' not null comment '数据来源（MANUAL人工 MQTT采集）',
    create_by         int                             null comment '创建者',
    create_time       datetime                        null comment '创建时间',
    update_by         int                             null comment '更新者',
    update_time       datetime                        null comment '更新时间',
    remark            varchar(500)   default ''       null comment '备注',
    constraint uk_mes_oee_eq_date_shift unique (equipment_id, record_date, shift_name),
    index idx_mes_oee_date (record_date)
)
    comment '设备OEE运行统计表' row_format = DYNAMIC;

-- 2. 新增菜单：设备与库存 -> 设备 OEE
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '设备 OEE', p.id, 3, 'mes/oee', 'mes/oee/index', 1, 0, 'C', '0', '1', 'mes:oee:list', 'Odometer'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '设备与库存' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'mes/oee');

-- 3. 新增菜单：生产执行 -> 工位终端
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '工位终端', p.id, 4, 'mes/terminal', 'mes/terminal/index', 1, 0, 'C', '0', '1', 'mes:workReport:add', 'Monitor'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '生产执行' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'mes/terminal');

-- 授权给 admin 角色
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id
FROM sys_role r
JOIN sys_menu m ON m.path IN ('mes/oee', 'mes/terminal')
WHERE r.role_key = 'admin' AND r.status = 1 AND r.del_flag = 0;

-- 4. 演示数据：设备 OEE 班次记录
INSERT IGNORE INTO mes_equipment_oee
    (equipment_id, record_date, shift_name, planned_minutes, downtime_minutes, downtime_reason, ideal_cycle_sec, total_output, good_output, availability_rate, performance_rate, quality_rate, oee_rate, source_type, remark)
SELECT e.id, '2026-12-17', '白班', 480, 35, 'CHANGEOVER', 120.00, 205, 201, 92.71, 92.13, 98.05, 83.74, 'MQTT', '正常换型35分钟'
FROM mes_equipment e WHERE e.equipment_code = 'EQ-CNC-001';

INSERT IGNORE INTO mes_equipment_oee
    (equipment_id, record_date, shift_name, planned_minutes, downtime_minutes, downtime_reason, ideal_cycle_sec, total_output, good_output, availability_rate, performance_rate, quality_rate, oee_rate, source_type, remark)
SELECT e.id, '2026-12-17', '白班', 480, 110, 'FAULT', 90.00, 210, 202, 77.08, 85.14, 96.19, 63.12, 'MQTT', '贴片机吸嘴气压告警停机'
FROM mes_equipment e WHERE e.equipment_code = 'EQ-SMT-001';

INSERT IGNORE INTO mes_equipment_oee
    (equipment_id, record_date, shift_name, planned_minutes, downtime_minutes, downtime_reason, ideal_cycle_sec, total_output, good_output, availability_rate, performance_rate, quality_rate, oee_rate, source_type, remark)
SELECT e.id, '2026-12-17', '白班', 480, 45, 'MATERIAL', 150.00, 158, 154, 90.63, 90.80, 97.47, 80.21, 'MANUAL', '等待温压传感器线边补料'
FROM mes_equipment e WHERE e.equipment_code = 'EQ-ASM-001';

INSERT IGNORE INTO mes_equipment_oee
    (equipment_id, record_date, shift_name, planned_minutes, downtime_minutes, downtime_reason, ideal_cycle_sec, total_output, good_output, availability_rate, performance_rate, quality_rate, oee_rate, source_type, remark)
SELECT e.id, '2026-12-17', '白班', 480, 65, 'QUALITY', 180.00, 125, 118, 86.46, 90.36, 94.40, 73.75, 'MQTT', '老化台RS485虚焊排查停线'
FROM mes_equipment e WHERE e.equipment_code = 'EQ-TST-001';

INSERT IGNORE INTO mes_equipment_oee
    (equipment_id, record_date, shift_name, planned_minutes, downtime_minutes, downtime_reason, ideal_cycle_sec, total_output, good_output, availability_rate, performance_rate, quality_rate, oee_rate, source_type, remark)
SELECT e.id, '2026-12-16', '白班', 480, 20, 'CHANGEOVER', 150.00, 178, 175, 95.83, 96.74, 98.31, 91.14, 'MQTT', '昨日平稳运行'
FROM mes_equipment e WHERE e.equipment_code = 'EQ-ASM-001';
