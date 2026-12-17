// 菜单树视图
export interface MenuTreeView {
    id?: number
    menuName: string
    menuType?: string
    parentId?: number
    path?: string
    status?: string
    visible?: string
    perms?: string
    component?: string
    disabled?: boolean
    orderNum?: number
    icon?: string
    children?: MenuTreeView[]
}

// 菜单输入
export interface MenuInput {
    id?: number
    menuName: string
    parentId?: number
    orderNum?: number
    path?: string
    component?: string
    frame?: boolean
    cache?: boolean
    menuType: string
    visible?: string
    status: string
    perms?: string
    icon?: string
}

// 菜单查询条件
export interface MenuSpecification {
    menuName?: string
    menuType?: string
    parentId?: number
    status?: string
}
