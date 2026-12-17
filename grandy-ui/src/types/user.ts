// 用户角色
export interface Role {
    id: number
    roleName: string
    roleKey: string
}

// 用户菜单/按钮权限项
export interface UserMenuPermission {
    id: number
    menuName: string
    menuType?: string
    path?: string
    component?: string
    visible?: string
    status?: string
    perms?: string
    icon?: string
}

// 用户视图
export interface UserView {
    id: number
    userName: string
    nickName: string
    phone?: string
    sex?: number
    createBy?: string
    updateBy?: string
    createTime?: string
    updateTime?: string
    roles: Role[]
}

// 当前登录用户详情（包含菜单与按钮权限）
export interface UserDetailView extends UserView {
    menus?: UserMenuPermission[]
}

// 用户输入
export interface UserInput {
    userName: string
    nickName: string
    sex?: number
    phone: string
    password: string
    roleIds: number[]
}

// 用户更新输入
export interface UserUpdateInput {
    id: number
    nickName: string
    sex?: number
    roleIds: number[]
}

// 修改密码输入
export interface UserPasswordInput {
    password: string
}

// 修改当前用户密码输入
export interface ChangeOwnPasswordInput {
    oldPassword: string
    newPassword: string
}

// 登录输入
export interface UserLoginInput {
    userName: string
    password: string
}

// 微信登录输入
export interface WxLoginInput {
    jsCode: string
    phoneCode: string
}

// 用户查询条件
export interface UserSpecification {
    userName?: string
    nickName?: string
    phone?: string
    sex?: number
    roleId?: number
    roleName?: string
}

// 在线用户
export interface OnlineUser {
    id: number
    userName: string
}

// 用户导出
export interface UserExportView {
    userName: string
    nickName: string
    phone: string
    sex: number
}
