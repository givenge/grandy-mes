import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import type { UserDetailView } from '@/types/user'
import { getUserInfo, logout } from '@/api/user'
import { getUserMenus } from '@/api/menu'
import type { MenuTreeView } from '@/types/menu'

function collectMenuPaths(menus: MenuTreeView[], parentPath = '', acc = new Set<string>()): Set<string> {
    for (const menu of menus) {
        if (menu.visible === '1' || menu.status === '0') continue
        const rawPath = menu.path?.trim()
        let fullPath = parentPath || '/'
        if (rawPath) {
            fullPath = rawPath.startsWith('/')
                ? rawPath
                : `${parentPath}/${rawPath}`.replace(/\/+/g, '/')
        }
        if (menu.menuType === 'C' && rawPath) {
            acc.add(fullPath)
        }
        if (menu.children?.length) {
            collectMenuPaths(menu.children, fullPath, acc)
        }
    }
    return acc
}

export const useUserStore = defineStore('user', () => {
    const token = ref<string>(localStorage.getItem('token') || '')
    const userInfo = ref<UserDetailView | null>(null)
    const menus = ref<MenuTreeView[]>([])
    const routesLoaded = ref(false)

    // 当前用户拥有的所有权限标识集合（包含菜单与按钮）
    const permissions = computed<Set<string>>(() => {
        const permSet = new Set<string>()
        const userMenus = userInfo.value?.menus || []
        for (const item of userMenus) {
            if (item.status === '0') continue
            const perm = item.perms?.trim()
            if (perm) {
                permSet.add(perm)
            }
        }
        return permSet
    })

    // 当前用户可访问的菜单路由路径集合
    const menuPaths = computed<Set<string>>(() => collectMenuPaths(menus.value))

    // 判断是否拥有指定权限（数组默认满足任意一个，mode === 'all' 时需全部满足）
    function hasPermission(required: string | string[], mode: 'any' | 'all' = 'any'): boolean {
        const list = Array.isArray(required) ? required : [required]
        const targets = list.map((item) => item.trim()).filter(Boolean)
        if (targets.length === 0) return true

        const current = permissions.value
        const isAdmin = (userInfo.value?.roles || []).some((r) => r.roleKey === 'admin')
        if (isAdmin || current.has('*:*:*') || current.has('*')) return true

        return mode === 'all'
            ? targets.every((perm) => current.has(perm))
            : targets.some((perm) => current.has(perm))
    }

    function hasMenuPath(path: string): boolean {
        const normalized = path.startsWith('/') ? path : `/${path}`
        return menuPaths.value.has(normalized)
    }

    // 设置 token
    function setToken(newToken: string) {
        token.value = newToken
        localStorage.setItem('token', newToken)
        menus.value = []
        routesLoaded.value = false
    }

    // 清除 token 与登录态
    function clearToken() {
        token.value = ''
        localStorage.removeItem('token')
        userInfo.value = null
        menus.value = []
        routesLoaded.value = false
    }

    // 获取用户信息（含角色与按钮权限）
    async function fetchUserInfo() {
        try {
            const res = await getUserInfo()
            userInfo.value = res.data
            return res.data
        } catch (error) {
            console.error('获取用户信息失败：', error)
            throw error
        }
    }

    // 获取当前用户菜单
    async function fetchMenus() {
        const res = await getUserMenus()
        menus.value = res.data || []
        return menus.value
    }

    function markRoutesLoaded() {
        routesLoaded.value = true
    }

    // 登出
    async function handleLogout() {
        try {
            await logout()
            clearToken()
        } catch (error) {
            console.error('登出失败：', error)
            throw error
        }
    }

    return {
        token,
        userInfo,
        menus,
        permissions,
        menuPaths,
        routesLoaded,
        hasPermission,
        hasMenuPath,
        setToken,
        clearToken,
        fetchUserInfo,
        fetchMenus,
        markRoutesLoaded,
        handleLogout
    }
})
