import { createRouter, createWebHistory, type RouteComponent, type RouteRecordRaw } from 'vue-router'
import { useUserStore } from '@/store/modules/user'
import type { MenuTreeView } from '@/types/menu'

const routes: RouteRecordRaw[] = [
    {
        path: '/login',
        name: 'Login',
        component: () => import('@/views/login/index.vue'),
        meta: { title: '登录' }
    },
    {
        path: '/',
        name: 'Layout',
        component: () => import('@/views/layout/index.vue'),
        children: []
    }
]

const router = createRouter({
    history: createWebHistory(),
    routes
})

const viewModules = import.meta.glob('../views/**/*.vue') as Record<string, () => Promise<unknown>>
const dynamicRouteNames = new Set<string>()

function normalizePath(path?: string, parentPath = '') {
    const value = path?.trim()
    if (!value) return parentPath || '/'
    if (value.startsWith('/')) return value
    return `${parentPath}/${value}`.replace(/\/+/g, '/')
}

function componentCandidates(component?: string) {
    if (!component) return []
    const value = component
        .replace(/^@\/views\//, '')
        .replace(/^views\//, '')
        .replace(/^\/+/, '')
        .replace(/\.vue$/, '')
    return [`../views/${value}.vue`, `../views/${value}/index.vue`]
}

function resolveView(component?: string, path?: string): RouteComponent | undefined {
    const candidates = [
        ...componentCandidates(component),
        ...componentCandidates(path),
        ...componentCandidates(path?.split('/').filter(Boolean).pop())
    ]
    const loader = candidates.map((candidate) => viewModules[candidate]).find(Boolean)
    return loader as RouteComponent | undefined
}

function routeName(path: string, id?: number) {
    return `Dynamic_${path.replace(/[^a-zA-Z0-9]+/g, '_')}_${id ?? 'route'}`
}

function isVisible(menu: MenuTreeView) {
    return menu.visible !== '1' && menu.status !== '0'
}

function addMenuRoutes(menus: MenuTreeView[], parentPath = '') {
    for (const menu of menus) {
        if (!isVisible(menu)) continue
        const path = normalizePath(menu.path, parentPath)
        const component = resolveView(menu.component, menu.path)

        if (component && menu.menuType !== 'M') {
            const name = routeName(path, menu.id)
            router.addRoute('Layout', {
                path,
                name,
                component,
                meta: { title: menu.menuName, icon: menu.icon, menuId: menu.id }
            })
            dynamicRouteNames.add(name)
        }

        if (menu.children?.length) addMenuRoutes(menu.children, path)
    }
}

function resetMenuRoutes() {
    for (const name of dynamicRouteNames) {
        if (router.hasRoute(name)) router.removeRoute(name)
    }
    dynamicRouteNames.clear()
}

function firstMenuPath(menus: MenuTreeView[], parentPath = ''): string | undefined {
    for (const menu of menus) {
        if (!isVisible(menu)) continue
        const path = normalizePath(menu.path, parentPath)
        const component = resolveView(menu.component, menu.path)
        if (component && menu.menuType !== 'M') return path
        const childPath = firstMenuPath(menu.children || [], path)
        if (childPath) return childPath
    }
    return undefined
}

// 路由守卫
router.beforeEach(async (to, _from, next) => {
    const userStore = useUserStore()

    if (to.path === '/login') {
        next()
        return
    }

    if (!userStore.token) {
        next('/login')
        return
    }

    if (!userStore.routesLoaded) {
        try {
            resetMenuRoutes()
            const [menus] = await Promise.all([
                userStore.fetchMenus(),
                userStore.userInfo ? Promise.resolve(userStore.userInfo) : userStore.fetchUserInfo()
            ])
            addMenuRoutes(menus)
            userStore.markRoutesLoaded()

            if (to.path === '/') {
                next({ path: firstMenuPath(menus) || '/login', replace: true })
                return
            }

            // 动态路由注册后重新匹配当前地址。
            if (router.resolve(to.fullPath).matched.length === 0) {
                next({ path: firstMenuPath(menus) || '/login', replace: true })
                return
            }

            // 首次刷新时目标地址尚未匹配到动态路由，需要重新匹配当前地址。
            next({ path: to.path, query: to.query, hash: to.hash, replace: true })
            return
        } catch (error) {
            console.error('加载用户菜单失败：', error)
            userStore.clearToken()
            next('/login')
            return
        }
    } else if (to.path === '/') {
        next({ path: firstMenuPath(userStore.menus) || '/login', replace: true })
        return
    }

    if (router.resolve(to.fullPath).matched.length === 0) {
        next({ path: firstMenuPath(userStore.menus) || '/login', replace: true })
        return
    }

    next()
})

export default router
