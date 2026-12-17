import request from '@/utils/request'
import type { Result } from '@/types/common'
import type { MenuTreeView, MenuInput, MenuSpecification } from '@/types/menu'

/**
 * 获取当前用户的菜单树
 */
export function getUserMenus(): Promise<Result<MenuTreeView[]>> {
    return request({
        url: '/user/menus',
        method: 'get'
    })
}

/**
 * 获取菜单树 (下拉选择用)
 */
export function getMenuTree(params?: MenuSpecification): Promise<Result<MenuTreeView[]>> {
    return request({
        url: '/menu/treeSelect',
        method: 'get',
        params
    })
}


/**
 * 获取菜单详情
 */
export function getMenuById(menuId: number): Promise<Result<MenuTreeView>> {
    return request({
        url: `/menu/${menuId}`,
        method: 'get'
    })
}

/**
 * 添加菜单
 */
export function addMenu(data: MenuInput): Promise<Result<void>> {
    return request({
        url: '/menu',
        method: 'post',
        data
    })
}

/**
 * 更新菜单
 */
export function updateMenu(data: MenuInput): Promise<Result<void>> {
    return request({
        url: '/menu',
        method: 'put',
        data
    })
}

/**
 * 删除菜单
 */
export function deleteMenu(menuIds: number[]): Promise<Result<void>> {
    return request({
        url: `/menu/${menuIds.join(',')}`,
        method: 'delete'
    })
}
