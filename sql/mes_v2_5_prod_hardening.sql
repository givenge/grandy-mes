-- ============================================================================
-- Grandy MES v2.5 (生产加固): 车间数据权限字段 + 按钮权限 + 标准工厂角色与账号
-- 默认测试密码均为: Mes@2026
-- ============================================================================

-- 1. sys_user 增加所属车间字段（幂等）
SET @col_exists := (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND column_name = 'workshop_id'
);
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE sys_user ADD COLUMN workshop_id bigint NULL COMMENT ''所属车间ID（为空表示全厂数据权限）'' AFTER openid',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 补齐 MES 按钮级权限（menu_type = 'F'）
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '物料新增', p.id, 1, '', '', 1, 0, 'F', '0', '1', 'mes:material:add', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/material' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:material:add');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '物料编辑', p.id, 2, '', '', 1, 0, 'F', '0', '1', 'mes:material:edit', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/material' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:material:edit');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '物料删除', p.id, 3, '', '', 1, 0, 'F', '0', '1', 'mes:material:remove', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/material' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:material:remove');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '工单新增', p.id, 1, '', '', 1, 0, 'F', '0', '1', 'mes:workOrder:add', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/workOrder' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:workOrder:add');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '工单编辑', p.id, 2, '', '', 1, 0, 'F', '0', '1', 'mes:workOrder:edit', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/workOrder' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:workOrder:edit');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '工单下达', p.id, 3, '', '', 1, 0, 'F', '0', '1', 'mes:workOrder:release', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/workOrder' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:workOrder:release');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '工单开工', p.id, 4, '', '', 1, 0, 'F', '0', '1', 'mes:workOrder:start', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/workOrder' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:workOrder:start');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '工单完工关闭', p.id, 5, '', '', 1, 0, 'F', '0', '1', 'mes:workOrder:complete', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/workOrder' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:workOrder:complete');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '工单删除', p.id, 6, '', '', 1, 0, 'F', '0', '1', 'mes:workOrder:remove', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/workOrder' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:workOrder:remove');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '派工新增', p.id, 1, '', '', 1, 0, 'F', '0', '1', 'mes:dispatch:add', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/dispatch' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:dispatch:add');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '派工操作', p.id, 2, '', '', 1, 0, 'F', '0', '1', 'mes:dispatch:edit', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/dispatch' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:dispatch:edit');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '派工删除', p.id, 3, '', '', 1, 0, 'F', '0', '1', 'mes:dispatch:remove', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/dispatch' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:dispatch:remove');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '质检录入', p.id, 1, '', '', 1, 0, 'F', '0', '1', 'mes:quality:add', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/quality' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:quality:add');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '质检编辑', p.id, 2, '', '', 1, 0, 'F', '0', '1', 'mes:quality:edit', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/quality' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:quality:edit');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '缺陷维护', p.id, 1, '', '', 1, 0, 'F', '0', '1', 'mes:defect:add', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/defectCode' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:defect:add');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '缺陷编辑', p.id, 2, '', '', 1, 0, 'F', '0', '1', 'mes:defect:edit', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/defectCode' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:defect:edit');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '追溯录入', p.id, 1, '', '', 1, 0, 'F', '0', '1', 'mes:trace:add', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/trace' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:trace:add');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '方案新增', p.id, 1, '', '', 1, 0, 'F', '0', '1', 'mes:inspectTemplate:add', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/inspectTemplate' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:inspectTemplate:add');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '方案编辑', p.id, 2, '', '', 1, 0, 'F', '0', '1', 'mes:inspectTemplate:edit', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/inspectTemplate' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:inspectTemplate:edit');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '返工新增', p.id, 1, '', '', 1, 0, 'F', '0', '1', 'mes:rework:add', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/rework' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:rework:add');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '返工闭环', p.id, 2, '', '', 1, 0, 'F', '0', '1', 'mes:rework:edit', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/rework' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:rework:edit');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '返工删除', p.id, 3, '', '', 1, 0, 'F', '0', '1', 'mes:rework:remove', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/rework' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:rework:remove');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '异常上报', p.id, 1, '', '', 1, 0, 'F', '0', '1', 'mes:exception:add', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/exception' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:exception:add');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '异常处理', p.id, 2, '', '', 1, 0, 'F', '0', '1', 'mes:exception:handle', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/exception' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:exception:handle');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '异常关闭', p.id, 3, '', '', 1, 0, 'F', '0', '1', 'mes:exception:close', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/exception' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:exception:close');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '设备点检报修', p.id, 1, '', '', 1, 0, 'F', '0', '1', 'mes:equipment:log', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/equipment' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:equipment:log');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT 'OEE录入与遥测', p.id, 1, '', '', 1, 0, 'F', '0', '1', 'mes:oee:add', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/oee' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:oee:add');
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '库存出入库', p.id, 1, '', '', 1, 0, 'F', '0', '1', 'mes:inventory:txn', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'mes/inventory' LIMIT 1) p WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'mes:inventory:txn');

-- 同步所有 MES 按钮权限给 admin
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id FROM sys_role r JOIN sys_menu m ON m.perms LIKE 'mes:%' WHERE r.role_key = 'admin' AND r.del_flag = 0;

-- 3. 创建 5 个标准制造工厂岗位角色
INSERT INTO sys_role (role_name, role_key, role_sort, status, del_flag, remark)
SELECT '生产计划员(PMC)', 'pmc', 3, 1, 0, '负责工单下达、BOM齐套与排产派工'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE role_key = 'pmc');

INSERT INTO sys_role (role_name, role_key, role_sort, status, del_flag, remark)
SELECT '产线操作员', 'operator', 4, 1, 0, '负责工位扫码报工、安灯呼叫与派工执行'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE role_key = 'operator');

INSERT INTO sys_role (role_name, role_key, role_sort, status, del_flag, remark)
SELECT '品质检验员(QC)', 'qc', 5, 1, 0, '负责来料/过程/成品检验、缺陷分析与返工CAPA'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE role_key = 'qc');

INSERT INTO sys_role (role_name, role_key, role_sort, status, del_flag, remark)
SELECT '仓库管理员(WMS)', 'warehouse', 6, 1, 0, '负责线边库领料发料、退料与成品入库'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE role_key = 'warehouse');

INSERT INTO sys_role (role_name, role_key, role_sort, status, del_flag, remark)
SELECT '设备维护员', 'maintenance', 7, 1, 0, '负责设备台账、点检报修、OEE监控与异常处理'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE role_key = 'maintenance');

-- 4. 角色菜单与按钮授权
-- 4.1 生产计划员 (pmc)
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id FROM sys_role r JOIN sys_menu m
  ON m.path IN ('dashboard', 'mes/agent', 'mes/material', 'mes/bom', 'mes/workshop', 'mes/route', 'mes/workOrder', 'mes/dispatch', 'mes/trace', 'mes/inventory')
  OR (m.parent_id = 0 AND m.menu_name IN ('基础主数据', '生产执行', '质量与异常', '设备与库存'))
  OR m.perms IN ('mes:workOrder:add', 'mes:workOrder:edit', 'mes:workOrder:release', 'mes:workOrder:start', 'mes:workOrder:complete', 'mes:dispatch:add', 'mes:dispatch:edit', 'mes:dispatch:remove', 'mes:agent:chat', 'mes:agent:action')
WHERE r.role_key = 'pmc';

-- 4.2 产线操作员 (operator)
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id FROM sys_role r JOIN sys_menu m
  ON m.path IN ('dashboard', 'mes/agent', 'mes/workOrder', 'mes/workReport', 'mes/dispatch', 'mes/terminal', 'mes/exception', 'mes/trace')
  OR (m.parent_id = 0 AND m.menu_name IN ('生产执行', '质量与异常'))
  OR m.perms IN ('mes:workReport:add', 'mes:dispatch:edit', 'mes:exception:add', 'mes:trace:add', 'mes:agent:chat')
WHERE r.role_key = 'operator';

-- 4.3 品质检验员 (qc)
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id FROM sys_role r JOIN sys_menu m
  ON m.path IN ('dashboard', 'mes/agent', 'mes/workOrder', 'mes/quality', 'mes/defectCode', 'mes/trace', 'mes/inspectTemplate', 'mes/rework', 'mes/exception')
  OR (m.parent_id = 0 AND m.menu_name IN ('生产执行', '质量与异常'))
  OR m.perms IN ('mes:quality:add', 'mes:quality:edit', 'mes:defect:add', 'mes:defect:edit', 'mes:trace:add', 'mes:inspectTemplate:add', 'mes:inspectTemplate:edit', 'mes:rework:add', 'mes:rework:edit', 'mes:exception:add', 'mes:exception:handle', 'mes:agent:chat')
WHERE r.role_key = 'qc';

-- 4.4 仓库管理员 (warehouse)
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id FROM sys_role r JOIN sys_menu m
  ON m.path IN ('dashboard', 'mes/agent', 'mes/material', 'mes/bom', 'mes/workOrder', 'mes/inventory')
  OR (m.parent_id = 0 AND m.menu_name IN ('基础主数据', '生产执行', '设备与库存'))
  OR m.perms IN ('mes:inventory:txn', 'mes:agent:chat')
WHERE r.role_key = 'warehouse';

-- 4.5 设备维护员 (maintenance)
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id FROM sys_role r JOIN sys_menu m
  ON m.path IN ('dashboard', 'mes/agent', 'mes/equipment', 'mes/oee', 'mes/exception')
  OR (m.parent_id = 0 AND m.menu_name IN ('质量与异常', '设备与库存'))
  OR m.perms IN ('mes:equipment:log', 'mes:oee:add', 'mes:exception:add', 'mes:exception:handle', 'mes:exception:close', 'mes:agent:chat')
WHERE r.role_key = 'maintenance';

-- 5. 创建 5 个标准工厂账号（密码均为 Mes@2026）
INSERT IGNORE INTO sys_user (user_name, password, nick_name, phone, sex, del_flag, workshop_id, remark)
VALUES
('pmc01', '$2a$10$AvlV9jHyzMLCrazDEhQQfuJcbbXIUCgWu61j3Zjs5xhPWcWnrDP9a', '李华(计划员)', '13800001001', 1, 0, NULL, '生产计划与排产调度'),
('op01',  '$2a$10$AvlV9jHyzMLCrazDEhQQfuJcbbXIUCgWu61j3Zjs5xhPWcWnrDP9a', '陈涛(操作员)', '13800001002', 1, 0, (SELECT id FROM mes_workshop WHERE workshop_code = 'WS-02' LIMIT 1), '总装集成车间操作员（绑定车间数据权限）'),
('qc01',  '$2a$10$AvlV9jHyzMLCrazDEhQQfuJcbbXIUCgWu61j3Zjs5xhPWcWnrDP9a', '赵静(质检员)', '13800001003', 0, 0, NULL, '品质部过程与成品检验员'),
('wms01', '$2a$10$AvlV9jHyzMLCrazDEhQQfuJcbbXIUCgWu61j3Zjs5xhPWcWnrDP9a', '王芳(仓管员)', '13800001004', 0, 0, NULL, '线边库物料发料与成品入库'),
('eq01',  '$2a$10$AvlV9jHyzMLCrazDEhQQfuJcbbXIUCgWu61j3Zjs5xhPWcWnrDP9a', '张伟(设备员)', '13800001005', 1, 0, NULL, '设备运维点检与OEE工程师');

-- 6. 绑定账号与角色
INSERT IGNORE INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id FROM sys_user u JOIN sys_role r ON (
    (u.user_name = 'pmc01' AND r.role_key = 'pmc') OR
    (u.user_name = 'op01'  AND r.role_key = 'operator') OR
    (u.user_name = 'qc01'  AND r.role_key = 'qc') OR
    (u.user_name = 'wms01' AND r.role_key = 'warehouse') OR
    (u.user_name = 'eq01'  AND r.role_key = 'maintenance')
);

-- 7. 清理默认空字符串审计列，避免 Jimmer 按 Long 关联解析 create_by/update_by 报错
UPDATE sys_user SET create_by = NULL WHERE create_by = '';
UPDATE sys_user SET update_by = NULL WHERE update_by = '';
UPDATE sys_role SET create_by = NULL WHERE create_by = '';
UPDATE sys_role SET update_by = NULL WHERE update_by = '';
UPDATE sys_menu SET create_by = NULL WHERE create_by = '';
UPDATE sys_menu SET update_by = NULL WHERE update_by = '';

