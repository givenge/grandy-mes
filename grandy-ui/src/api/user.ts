import request from '@/utils/request'
import type { Result, Page, PageQuery } from '@/types/common'
import type {
    UserView,
    UserDetailView,
    UserInput,
    UserUpdateInput,
    UserPasswordInput,
    ChangeOwnPasswordInput,
    UserLoginInput,
    UserSpecification,
    OnlineUser
} from '@/types/user'

/**
 * 用户登录
 */
export function login(data: UserLoginInput): Promise<Result<void>> {
    return request({
        url: '/user/login',
        method: 'post',
        data
    })
}


/**
 * 登出
 */
export function logout(): Promise<Result<void>> {
    return request({
        url: '/user/logout',
        method: 'get'
    })
}

/**
 * 获取当前登录用户信息
 */
export function getUserInfo(): Promise<Result<UserDetailView>> {
    return request({
        url: '/user/info',
        method: 'get'
    })
}

/**
 * 获取用户详情
 */
export function getUserById(userId: number): Promise<Result<UserView>> {
    return request({
        url: `/user/${userId}`,
        method: 'get'
    })
}

/**
 * 分页查询用户
 */
export function getUserPage(
    params: UserSpecification & PageQuery
): Promise<Result<Page<UserView>>> {
    return request({
        url: '/user/page',
        method: 'get',
        params
    })
}

/**
 * 添加用户
 */
export function addUser(data: UserInput): Promise<Result<void>> {
    return request({
        url: '/user',
        method: 'post',
        data
    })
}

/**
 * 更新用户
 */
export function updateUser(data: UserUpdateInput): Promise<Result<void>> {
    return request({
        url: '/user',
        method: 'put',
        data
    })
}

/**
 * 修改用户密码
 */
export function updateUserPassword(userId: number, data: UserPasswordInput): Promise<Result<void>> {
    return request({
        url: `/user/${userId}/password`,
        method: 'put',
        data
    })
}

/**
 * 修改当前用户密码
 */
export function changeOwnPassword(data: ChangeOwnPasswordInput): Promise<Result<void>> {
    return request({
        url: '/user/password',
        method: 'put',
        data
    })
}

/**
 * 导出用户
 */
export function exportUser(params: UserSpecification): Promise<any> {
    return request({
        url: '/user/export',
        method: 'get',
        params,
        responseType: 'blob',
        // 需要获取响应头信息
        headers: {
            'responseType': 'blob'
        }
    })
}

/**
 * 获取在线用户列表
 */
export function getOnlineUsers(userId?: number): Promise<Result<OnlineUser[]>> {
    return request({
        url: '/user/onlineUsers',
        method: 'get',
        params: { userId }
    })
}

/**
 * 踢出用户
 */
export function kickOut(id: number): Promise<Result<void>> {
    return request({
        url: `/user/kickOut/${id}`,
        method: 'get'
    })
}
