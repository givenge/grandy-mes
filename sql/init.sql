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
