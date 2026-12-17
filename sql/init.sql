create table sys_menu
(
    id          int auto_increment comment '菜单ID'
        primary key,
    menu_name   varchar(50)              not null comment '菜单名称',
    parent_id   bigint       default 0   null comment '父菜单ID',
    order_num   int          default 0   null comment '显示顺序',
    path        varchar(200) default ''  null comment '路由地址',
    component   varchar(255)             null comment '组件路径',
    query       varchar(255)             null comment '路由参数',
    route_name  varchar(50)  default ''  null comment '路由名称',
    is_frame    int          default 1   null comment '是否为外链（0是 1否）',
    is_cache    int          default 0   null comment '是否缓存（0缓存 1不缓存）',
    menu_type   char         default ''  null comment '菜单类型（M目录 C菜单 F按钮）',
    visible     char         default '0' null comment '菜单状态（0显示 1隐藏）',
    status      char         default '0' null comment '菜单状态（0正常 1停用）',
    perms       varchar(100)             null comment '权限标识',
    icon        varchar(100) default '#' null comment '菜单图标',
    create_by   varchar(64)  default ''  null comment '创建者',
    create_time datetime                 null comment '创建时间',
    update_by   varchar(64)  default ''  null comment '更新者',
    update_time datetime                 null comment '更新时间',
    remark      varchar(500) default ''  null comment '备注'
)
    comment '菜单权限表' row_format = DYNAMIC;

create table sys_oper_log
(
    id             int auto_increment comment '日志主键'
        primary key,
    title          varchar(50)   default '' null comment '模块标题',
    business_type  int           default 0  null comment '业务类型（0其它 1新增 2修改 3删除）',
    method         varchar(200)  default '' null comment '方法名称',
    request_method varchar(10)   default '' null comment '请求方式',
    operator_type  int           default 0  null comment '操作类别（0其它 1后台用户 2手机端用户）',
    oper_name      varchar(50)   default '' null comment '操作人员',
    oper_url       varchar(255)  default '' null comment '请求URL',
    oper_ip        varchar(128)  default '' null comment '主机地址',
    oper_param     varchar(2000) default '' null comment '请求参数',
    json_result    varchar(2000) default '' null comment '返回参数',
    status         int           default 0  null comment '操作状态（0正常 1异常）',
    error_msg      varchar(2000) default '' null comment '错误消息',
    oper_time      datetime                 null comment '操作时间',
    cost_time      bigint        default 0  null comment '消耗时间'
)
    comment '操作日志记录' row_format = DYNAMIC;

create index idx_sys_oper_log_bt
    on sys_oper_log (business_type);

create index idx_sys_oper_log_ot
    on sys_oper_log (oper_time);

create index idx_sys_oper_log_s
    on sys_oper_log (status);

create table sys_role
(
    id          int auto_increment
        primary key,
    role_name   varchar(32)            null,
    role_key    varchar(255)           null,
    role_sort   int                    null,
    status      int                    null,
    del_flag    tinyint     default 0  null comment '删除标志（0代表存在 2代表删除）',
    create_by   varchar(64) default '' null comment '创建者',
    create_time datetime               null comment '创建时间',
    update_by   varchar(64) default '' null comment '更新者',
    update_time datetime               null comment '更新时间',
    remark      varchar(500)           null comment '备注'
);

create table sys_role_menu
(
    role_id int not null comment '角色ID',
    menu_id int not null comment '菜单ID',
    primary key (role_id, menu_id)
)
    comment '角色和菜单关联表' row_format = DYNAMIC;

create table sys_user
(
    id          int auto_increment
        primary key,
    user_name   varchar(32)             null,
    password    varchar(100) default '' null comment '密码',
    nick_name   varchar(32)             null,
    phone       varchar(16)             null,
    openid      varchar(128)            null,
    sex         tinyint                 null comment '1-男 0-女',
    del_flag    tinyint      default 0  null comment '删除标志（0代表存在 2代表删除）',
    create_by   varchar(64)  default '' null comment '创建者',
    create_time datetime                null comment '创建时间',
    update_by   varchar(64)  default '' null comment '更新者',
    update_time datetime                null comment '更新时间',
    remark      varchar(500)            null comment '备注',
    constraint uni_phone
        unique (phone),
    constraint uni_username
        unique (user_name),
    constraint uni_openid
        unique (openid)
);

create table sys_user_role
(
    user_id int not null,
    role_id int not null,
    primary key (user_id, role_id)
);

create table sys_message
(
    id          bigint auto_increment primary key,
    type        varchar(32)  not null comment '消息类型: ALARM, SYSTEM, NOTICE',
    title       varchar(200) not null comment '标题',
    content     text         not null comment '内容',
    receiver_id int          not null comment '接收者ID',
    is_read     tinyint(1)   not null default 0 comment '是否已读',
    extras      json         null comment '扩展信息',
    create_by   int          null,
    create_time datetime     null,
    update_by   int          null,
    update_time datetime     null,
    remark      varchar(500) null,
    index idx_sys_message_receiver_read (receiver_id, is_read),
    index idx_sys_message_create_time (create_time)
)
    comment '消息通知' row_format = DYNAMIC;

-- 后台菜单种子数据（与 grandy-ui 当前页面对应）
INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '首页', 0, 0, 'dashboard', 'dashboard/index', 1, 0, 'C', '0', '1', '', 'HomeFilled'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'dashboard');

INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '系统管理', 0, 1, '', '', 1, 0, 'M', '0', '1', '', 'Setting'
WHERE NOT EXISTS (
    SELECT 1 FROM sys_menu WHERE parent_id = 0 AND menu_name = '系统管理'
);

INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '用户管理', p.id, 0, 'system/user', 'user/index', 1, 0, 'C', '0', '1', 'system:user:list', 'User'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '系统管理' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'system/user');

INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '在线用户', p.id, 1, 'system/user/online', 'user/online', 1, 0, 'C', '0', '1', 'system:user:online', 'UserFilled'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '系统管理' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'system/user/online');

INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '角色管理', p.id, 2, 'system/role', 'role/index', 1, 0, 'C', '0', '1', 'system:role:list', 'UserFilled'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '系统管理' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'system/role');

INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '菜单管理', p.id, 3, 'system/menu', 'menu/index', 1, 0, 'C', '0', '1', 'system:menu:list', 'Menu'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '系统管理' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'system/menu');

INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '消息通知', p.id, 4, 'system/message', 'message/index', 1, 0, 'C', '0', '1', 'system:message:list', 'Bell'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '系统管理' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'system/message');

INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '操作日志', p.id, 5, 'system/operLog', 'operLog/index', 1, 0, 'C', '0', '1', 'system:operLog:list', 'Document'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '系统管理' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'system/operLog');

-- 后台按钮权限种子数据（menu_type = 'F'）
-- 用户管理按钮
INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '新增用户', p.id, 1, '', '', 1, 0, 'F', '0', '1', 'system:user:add', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'system/user' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:user:add');

INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '编辑用户', p.id, 2, '', '', 1, 0, 'F', '0', '1', 'system:user:edit', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'system/user' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:user:edit');

INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '修改密码', p.id, 3, '', '', 1, 0, 'F', '0', '1', 'system:user:resetPwd', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'system/user' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:user:resetPwd');

INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '导出用户', p.id, 4, '', '', 1, 0, 'F', '0', '1', 'system:user:export', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'system/user' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:user:export');

-- 在线用户按钮
INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '踢出用户', p.id, 1, '', '', 1, 0, 'F', '0', '1', 'system:user:kickout', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'system/user/online' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:user:kickout');

-- 角色管理按钮
INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '新增角色', p.id, 1, '', '', 1, 0, 'F', '0', '1', 'system:role:add', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'system/role' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:role:add');

INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '编辑角色', p.id, 2, '', '', 1, 0, 'F', '0', '1', 'system:role:edit', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'system/role' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:role:edit');

INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '删除角色', p.id, 3, '', '', 1, 0, 'F', '0', '1', 'system:role:remove', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'system/role' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:role:remove');

-- 菜单管理按钮
INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '新增菜单', p.id, 1, '', '', 1, 0, 'F', '0', '1', 'system:menu:add', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'system/menu' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:menu:add');

INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '编辑菜单', p.id, 2, '', '', 1, 0, 'F', '0', '1', 'system:menu:edit', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'system/menu' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:menu:edit');

INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '删除菜单', p.id, 3, '', '', 1, 0, 'F', '0', '1', 'system:menu:remove', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'system/menu' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:menu:remove');

-- 消息通知按钮
INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '标记已读', p.id, 1, '', '', 1, 0, 'F', '0', '1', 'system:message:read', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'system/message' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:message:read');

INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '删除消息', p.id, 2, '', '', 1, 0, 'F', '0', '1', 'system:message:remove', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'system/message' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:message:remove');

-- 操作日志按钮
INSERT INTO sys_menu
    (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '查看日志详情', p.id, 1, '', '', 1, 0, 'F', '0', '1', 'system:operLog:detail', '#'
FROM (SELECT id FROM sys_menu WHERE path = 'system/operLog' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:operLog:detail');

-- 修正已有菜单与按钮的可用状态，并将当前菜单与按钮全部授权给 admin 角色
UPDATE sys_menu
SET visible = '0', status = '1'
WHERE path IN ('dashboard', 'system/user', 'system/user/online', 'system/role', 'system/menu', 'system/message', 'system/operLog')
   OR (parent_id = 0 AND menu_name = '系统管理')
   OR perms IN (
       'system:user:add', 'system:user:edit', 'system:user:resetPwd', 'system:user:export',
       'system:user:kickout',
       'system:role:add', 'system:role:edit', 'system:role:remove',
       'system:menu:add', 'system:menu:edit', 'system:menu:remove',
       'system:message:read', 'system:message:remove',
       'system:operLog:detail'
   );

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id
FROM sys_role r
JOIN sys_menu m ON m.path IN ('dashboard', 'system/user', 'system/user/online', 'system/role', 'system/menu', 'system/message', 'system/operLog')
              OR (m.parent_id = 0 AND m.menu_name = '系统管理')
              OR m.perms IN (
                  'system:user:add', 'system:user:edit', 'system:user:resetPwd', 'system:user:export',
                  'system:user:kickout',
                  'system:role:add', 'system:role:edit', 'system:role:remove',
                  'system:menu:add', 'system:menu:edit', 'system:menu:remove',
                  'system:message:read', 'system:message:remove',
                  'system:operLog:detail'
              )
WHERE r.role_key = 'admin' AND r.status = 1 AND r.del_flag = 0;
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


-- ============================================================================
-- Grandy MES v2.2 (Sprint 2.2): 工位排产派工 & 工序防错/电子SOP
-- ============================================================================

ALTER TABLE mes_process
    ADD COLUMN sop_title   varchar(128) default '' null comment '电子SOP标题' after standard_time,
    ADD COLUMN sop_url     varchar(500) default '' null comment '电子SOP附件链接(PDF/图片)' after sop_title,
    ADD COLUMN sop_content text                    null comment '电子作业指导书正文(Markdown)' after sop_url;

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

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '排产与派工', p.id, 3, 'mes/dispatch', 'mes/dispatch/index', 1, 0, 'C', '0', '1', 'mes:dispatch:list', 'Calendar'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '生产执行' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'mes/dispatch');

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id
FROM sys_role r
JOIN sys_menu m ON m.path = 'mes/dispatch'
WHERE r.role_key = 'admin' AND r.status = 1 AND r.del_flag = 0;

-- ============================================================================
-- Grandy MES v2.3 (Sprint 2.3): 设备 OEE 分析 + MQTT 采集 & 工位触控终端
-- ============================================================================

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

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '设备 OEE', p.id, 3, 'mes/oee', 'mes/oee/index', 1, 0, 'C', '0', '1', 'mes:oee:list', 'Odometer'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '设备与库存' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'mes/oee');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon)
SELECT '工位终端', p.id, 4, 'mes/terminal', 'mes/terminal/index', 1, 0, 'C', '0', '1', 'mes:workReport:add', 'Monitor'
FROM (SELECT id FROM sys_menu WHERE parent_id = 0 AND menu_name = '生产执行' ORDER BY id LIMIT 1) p
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'mes/terminal');

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id
FROM sys_role r
JOIN sys_menu m ON m.path IN ('mes/oee', 'mes/terminal')
WHERE r.role_key = 'admin' AND r.status = 1 AND r.del_flag = 0;

-- ============================================================================
-- Grandy MES v2.4 (P0-3 补齐): 检验方案模板 & 不良品返工 / CAPA 闭环
-- ============================================================================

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

-- ============================================================================
-- Grandy MES v2.5 (生产加固): sys_user 车间隔离字段 & 角色/账号/按钮权限见 sql/mes_v2_5_prod_hardening.sql
-- ============================================================================
ALTER TABLE sys_user ADD COLUMN workshop_id bigint NULL COMMENT '所属车间ID（为空表示全厂数据权限）' AFTER openid;
