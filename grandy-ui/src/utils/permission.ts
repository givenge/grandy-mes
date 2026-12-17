import { useUserStore } from '@/store/modules/user'

/**
 * 判断当前用户是否拥有指定权限（传入数组时满足任意一个即可）
 */
export function hasPermission(required: string | string[]): boolean {
    const userStore = useUserStore()
    return userStore.hasPermission(required, 'any')
}

/**
 * 判断当前用户是否同时拥有所有指定权限
 */
export function hasAllPermissions(required: string[]): boolean {
    const userStore = useUserStore()
    return userStore.hasPermission(required, 'all')
}

/**
 * 判断当前用户是否拥有指定菜单路由访问权限
 */
export function hasMenuPath(path: string): boolean {
    const userStore = useUserStore()
    return userStore.hasMenuPath(path)
}
