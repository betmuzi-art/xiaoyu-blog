import type { Directive, DirectiveBinding } from 'vue';
import { usePermission } from '@/composables/usePermission';

/**
 * 权限指令（参考若依 v-hasPermi / v-hasRole）
 * 
 * 用法：
 * 1. v-permission="['article:publish']" - 需要指定权限码
 * 2. v-permission="['article:publish', 'article:edit']" - 需要任意一个权限
 * 3. v-permission.all="['article:publish', 'article:edit']" - 需要同时拥有
 * 4. v-permission.role="['ROLE_ADMIN']" - 按角色检查
 * 5. v-permission.role.all="['ROLE_ADMIN', 'ROLE_MODERATOR']" - 需要同时拥有多个角色
 */
export const permission: Directive = {
  mounted(el: HTMLElement, binding: DirectiveBinding) {
    checkPermission(el, binding);
  },
  updated(el: HTMLElement, binding: DirectiveBinding) {
    checkPermission(el, binding);
  }
};

function checkPermission(el: HTMLElement, binding: DirectiveBinding) {
  const { value, modifiers } = binding;
  const { hasAnyPermission, hasAllPermissions, hasAnyRole, hasAllRoles } = usePermission();

  if (!Array.isArray(value) || value.length === 0) {
    console.error('v-permission 指令需要指定权限/角色数组');
    return;
  }

  let hasPermission = false;

  if (modifiers.role) {
    hasPermission = modifiers.all ? hasAllRoles(value) : hasAnyRole(value);
  } else {
    hasPermission = modifiers.all ? hasAllPermissions(value) : hasAnyPermission(value);
  }

  if (!hasPermission) {
    el.style.display = 'none';
  } else {
    el.style.display = '';
  }
}

/**
 * 角色指令（别名，等同于 v-permission.role）
 */
export const role: Directive = {
  mounted(el: HTMLElement, binding: DirectiveBinding) {
    checkPermission(el, {
      ...binding,
      modifiers: {
        ...binding.modifiers,
        role: true
      }
    } as DirectiveBinding);
  },
  updated(el: HTMLElement, binding: DirectiveBinding) {
    checkPermission(el, {
      ...binding,
      modifiers: {
        ...binding.modifiers,
        role: true
      }
    } as DirectiveBinding);
  }
};

export default permission;
