// 角色视图
export interface RoleView {
    id: number
    roleName: string
    roleKey: string
    roleSort: number
    status: string
    createBy?: string
    updateBy?: string
    createTime?: string
    updateTime?: string
    menus?: any[]
}

// 角色输入
export interface RoleInput {
    id?: number
    roleName: string
    roleKey: string
    roleSort?: number
    status?: string
    menuIds: number[]
}

// 角色查询条件
export interface RoleSpecification {
    roleName?: string
    roleKey?: string
    status?: string
}
