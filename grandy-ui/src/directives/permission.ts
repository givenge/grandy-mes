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
    const allowed = userStore.hasPermission(value, mode)
    if (!allowed) {
        if (el.dataset.origDisplay === undefined) {
            el.dataset.origDisplay = el.style.display || ''
        }
        el.style.display = 'none'
        el.setAttribute('aria-hidden', 'true')
    } else if (el.dataset.origDisplay !== undefined) {
        el.style.display = el.dataset.origDisplay
        el.removeAttribute('aria-hidden')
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
