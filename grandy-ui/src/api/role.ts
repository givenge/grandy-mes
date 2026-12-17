import request from '@/utils/request'
import type { Result } from '@/types/common'
import type { RoleView, RoleInput, RoleSpecification } from '@/types/role'

/**
 * 获取角色列表
 */
export function getRoleList(params?: RoleSpecification): Promise<Result<RoleView[]>> {
    return request({
        url: '/role/list',
        method: 'get',
        params
    })
}

/**
 * 获取角色详情
 */
export function getRoleById(roleId: number): Promise<Result<RoleView>> {
    return request({
        url: `/role/${roleId}`,
        method: 'get'
    })
}

/**
 * 添加角色
 */
export function addRole(data: RoleInput): Promise<Result<void>> {
    return request({
        url: '/role',
        method: 'post',
        data
    })
}

/**
 * 更新角色
 */
export function updateRole(data: RoleInput): Promise<Result<void>> {
    return request({
        url: '/role',
        method: 'put',
        data
    })
}

/**
 * 删除角色
 */
export function deleteRole(roleIds: number[]): Promise<Result<void>> {
    return request({
        url: `/role/${roleIds.join(',')}`,
        method: 'delete'
    })
}
