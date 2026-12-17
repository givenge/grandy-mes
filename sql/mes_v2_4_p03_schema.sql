-- ============================================================================
-- Grandy MES v2.4 (P0-3 补齐): 检验方案模板 & 不良品返工 / CAPA 闭环
-- ============================================================================

-- 1. 检验方案模板主表
CREATE TABLE IF NOT EXISTS mes_inspect_template
(
    id            bigint auto_increment comment '检验方案ID' primary key,
    template_code varchar(64)                 not null comment '方案编码',
    template_name varchar(128)                not null comment '方案名称',
    material_id   bigint                      null comment '适用物料ID（为空表示通用）',
    inspect_type  varchar(32) default 'IPQC'  not null comment '检验类型（IQC来料 IPQC过程 FQC成品）',
    version       varchar(32) default 'V1'    not null comment '版本号',
    status        tinyint     default 1       not null comment '状态（1启用 0停用）',
    del_flag      tinyint     default 0       not null comment '删除标志（0存在 2删除）',
    create_by     int                         null comment '创建者',
    create_time   datetime                    null comment '创建时间',
    update_by     int                         null comment '更新者',
    update_time   datetime                    null comment '更新时间',
    remark        varchar(500) default ''     null comment '备注',
    constraint uk_mes_inspect_tpl_code unique (template_code),
    index idx_mes_inspect_tpl_mat (material_id, inspect_type)
)
    comment '检验方案模板表' row_format = DYNAMIC;

-- 2. 检验方案检验项明细表
CREATE TABLE IF NOT EXISTS mes_inspect_template_item
(
    id             bigint auto_increment comment '检验项ID' primary key,
    template_id    bigint                     not null comment '检验方案ID',
    item_name      varchar(128)               not null comment '检验项名称',
    inspect_method varchar(128) default ''    null comment '检验工具/方法',
    standard_value varchar(64)  default ''    null comment '标准值/要求',
    lower_limit    decimal(14, 4)             null comment '公差下限',
    upper_limit    decimal(14, 4)             null comment '公差上限',
    unit           varchar(32)  default ''    null comment '单位',
    item_order     int          default 1     not null comment '排序号',
    create_by      int                        null comment '创建者',
    create_time    datetime                   null comment '创建时间',
    update_by      int                        null comment '更新者',
    update_time    datetime                   null comment '更新时间',
    remark         varchar(500) default ''    null comment '备注',
    index idx_mes_inspect_item_tpl (template_id)
)
    comment '检验方案检验项明细表' row_format = DYNAMIC;

-- 3. 不良品返工与 CAPA 纠正措施单
CREATE TABLE IF NOT EXISTS mes_rework_order
(
    id                 bigint auto_increment comment '返工单ID' primary key,
    rework_no          varchar(64)                    not null comment '返工单号',
    quality_record_id  bigint                         null comment '来源质检记录ID',
    work_order_id      bigint                         not null comment '关联生产工单ID',
    material_id        bigint                         not null comment '产品物料ID',
    defect_code        varchar(64)   default ''       null comment '缺陷代码/原因',
    rework_qty         decimal(14, 2) default 0.00    not null comment '待返工数量',
    completed_qty      decimal(14, 2) default 0.00    not null comment '返工合格数',
    scrap_qty          decimal(14, 2) default 0.00    not null comment '返工报废数',
    root_cause         varchar(500)  default ''       null comment '根因分析(RCA)',
    corrective_action  varchar(500)  default ''       null comment '纠正与预防措施(CAPA)',
    owner_name         varchar(64)   default ''       null comment '责任人',
    status             varchar(32)   default 'OPEN'   not null comment '状态（OPEN待处理 IN_PROGRESS返工中 CLOSED已闭环）',
    plan_finish_time   datetime                       null comment '计划完成时间',
    actual_finish_time datetime                       null comment '实际闭环时间',
    create_by          int                            null comment '创建者',
    create_time        datetime                       null comment '创建时间',
    update_by          int                            null comment '更新者',
    update_time        datetime                       null comment '更新时间',
    remark             varchar(500)  default ''       null comment '备注',
    constraint uk_mes_rework_no unique (rework_no),
    index idx_mes_rework_wo (work_order_id),
    index idx_mes_rework_qr (quality_record_id)
)
    comment '不良品返工与CAPA单表' row_format = DYNAMIC;

-- 4. 新增菜单：质量与异常 -> 检验方案、返工与CAPA
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '检验方案', p.id, 5, 'mes/inspectTemplate', 'mes/inspectTemplate/index', 1, 0, 'C', '0', '1', 'mes:inspectTemplate:list', 'DocumentChecked'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '质量与异常' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'mes/inspectTemplate');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '返工与CAPA', p.id, 6, 'mes/rework', 'mes/rework/index', 1, 0, 'C', '0', '1', 'mes:rework:list', 'RefreshLeft'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '质量与异常' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'mes/rework');

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id
FROM sys_role r
JOIN sys_menu m ON m.path IN ('mes/inspectTemplate', 'mes/rework')
WHERE r.role_key = 'admin' AND r.status = 1 AND r.del_flag = 0;

-- 5. 演示数据：检验方案模板及检验项
INSERT IGNORE INTO mes_inspect_template (template_code, template_name, material_id, inspect_type, version, status, del_flag, remark)
SELECT 'TPL-IPQC-GD3000', 'GD-3000 智能电控箱过程检验方案', m.id, 'IPQC', 'V1', 1, 0, '覆盖总装扭矩、空载电流与孔位公差'
FROM mes_material m WHERE m.material_code = 'MAT-FIN-001';

INSERT IGNORE INTO mes_inspect_template (template_code, template_name, material_id, inspect_type, version, status, del_flag, remark)
SELECT 'TPL-IQC-SENSOR', '温压传感器来料抽检方案', m.id, 'IQC', 'V1', 1, 0, '零点漂移与供电阻抗抽检'
FROM mes_material m WHERE m.material_code = 'MAT-RAW-004';

INSERT INTO mes_inspect_template_item (template_id, item_name, inspect_method, standard_value, lower_limit, upper_limit, unit, item_order)
SELECT t.id, '安装孔位公差', '三坐标测量仪', '10.00 ±0.02', 9.9800, 10.0200, 'mm', 1
FROM mes_inspect_template t
WHERE t.template_code = 'TPL-IPQC-GD3000'
  AND NOT EXISTS (SELECT 1 FROM mes_inspect_template_item i WHERE i.template_id = t.id AND i.item_name = '安装孔位公差');

INSERT INTO mes_inspect_template_item (template_id, item_name, inspect_method, standard_value, lower_limit, upper_limit, unit, item_order)
SELECT t.id, '整机空载电流', 'DC24V 稳压源/万用表', '150 ±30', 120.0000, 180.0000, 'mA', 2
FROM mes_inspect_template t
WHERE t.template_code = 'TPL-IPQC-GD3000'
  AND NOT EXISTS (SELECT 1 FROM mes_inspect_template_item i WHERE i.template_id = t.id AND i.item_name = '整机空载电流');

INSERT INTO mes_inspect_template_item (template_id, item_name, inspect_method, standard_value, lower_limit, upper_limit, unit, item_order)
SELECT t.id, 'M4锁附螺丝扭矩', '数显扭力扳手', '1.80 ±0.10', 1.7000, 1.9000, 'N·m', 3
FROM mes_inspect_template t
WHERE t.template_code = 'TPL-IPQC-GD3000'
  AND NOT EXISTS (SELECT 1 FROM mes_inspect_template_item i WHERE i.template_id = t.id AND i.item_name = 'M4锁附螺丝扭矩');

INSERT INTO mes_inspect_template_item (template_id, item_name, inspect_method, standard_value, lower_limit, upper_limit, unit, item_order)
SELECT t.id, '传感器零点输出', '标准压力源校准台', '4.00 ±0.05', 3.9500, 4.0500, 'mA', 1
FROM mes_inspect_template t
WHERE t.template_code = 'TPL-IQC-SENSOR'
  AND NOT EXISTS (SELECT 1 FROM mes_inspect_template_item i WHERE i.template_id = t.id AND i.item_name = '传感器零点输出');

-- 6. 演示数据：不良品返工/CAPA 单
INSERT IGNORE INTO mes_rework_order
    (rework_no, quality_record_id, work_order_id, material_id, defect_code, rework_qty, completed_qty, scrap_qty, root_cause, corrective_action, owner_name, status, plan_finish_time, remark)
SELECT 'RW20261217001',
       (SELECT id FROM mes_quality_record WHERE result = 'FAIL' ORDER BY id LIMIT 1),
       o.id, o.material_id, 'DEF-FUNC-001 RS485通讯端子虚焊/丢包', 4.00, 2.00, 0.00,
       '总装工位端子压接模头松动导致压接深度不足',
       '更换压接模头并增加首件拉力抽检与通讯满载老化复测',
       '周明', 'IN_PROGRESS', '2026-12-18 18:00:00', '急单返工中，优先复检放行'
FROM mes_work_order o WHERE o.order_no = 'WO20261217002';
