import type { Directive, DirectiveBinding } from 'vue'
import { useUserStore } from '@/store/modules/user'

type PermissionValue = string | string[] | undefined

function checkPermission(el: HTMLElement, binding: DirectiveBinding<PermissionValue>) {
    const { value, modifiers } = binding
    if (!value || (Array.isArray(value) && value.length === 0)) {
        return
    }

    const userStore = useUserStore()
    const mode = modifiers.all ? 'all' : 'any'
    if (!userStore.hasPermission(value, mode)) {
        el.parentNode?.removeChild(el)
    }
}

export const permissionDirective: Directive<HTMLElement, PermissionValue> = {
    mounted(el, binding) {
        checkPermission(el, binding)
    },
    updated(el, binding) {
        checkPermission(el, binding)
    }
}
