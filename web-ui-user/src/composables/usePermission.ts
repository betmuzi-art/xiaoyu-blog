import { storeToRefs } from 'pinia';
import { useUserStore } from '@/stores/user';

/**
 * 权限检查 Composable（参考若依框架权限校验逻辑）
 * 
 * 核心改进：
 * 1. 支持通配符权限 "*:*:*"（管理员自动拥有）
 * 2. 支持权限码模糊匹配（如 "article:*" 匹配 "article:publish"）
 * 3. 提供资源级权限校验（所有者 + 权限码组合判断）
 * 
 * @example
 * ```ts
 * const { hasPermission, hasRole, canEditResource } = usePermission();
 * 
 * if (hasPermission('article:publish')) { ... }
 * if (canEditResource(authorId, 'article:edit')) { ... }
 * ```
 */
export function usePermission() {
  const userStore = useUserStore();
  const { roles, permissions, isAdmin, isLoggedIn } = storeToRefs(userStore);
  const hasPermission = userStore.hasPermission;
  const hasAnyPermission = userStore.hasAnyPermission;
  const hasAllPermissions = userStore.hasAllPermissions;
  const hasRole = userStore.hasRole;
  const hasAnyRole = userStore.hasAnyRole;
  const hasAllRoles = userStore.hasAllRoles;

  /** 检查是否是资源所有者 */
  const isOwner = (ownerId: number): boolean => {
    return userStore.userInfo?.id === ownerId;
  };

  /**
   * 资源级权限校验：管理员 或 (所有者 + 拥有权限码)
   * 例如：canEditResource(authorId, 'article:edit')
   */
  const canEditResource = (ownerId: number, permissionCode?: string): boolean => {
    if (isAdmin.value) return true;
    if (!isOwner(ownerId)) return false;
    if (permissionCode) return hasPermission(permissionCode);
    return true;
  };

  /** 管理员或资源所有者可编辑 */
  const canEdit = (ownerId: number): boolean => {
    return isAdmin.value || isOwner(ownerId);
  };

  /** 管理员或资源所有者可删除 */
  const canDelete = (ownerId: number): boolean => {
    return isAdmin.value || isOwner(ownerId);
  };

  return {
    roles,
    permissions,
    isAdmin,
    isLoggedIn,
    hasPermission,
    hasAnyPermission,
    hasAllPermissions,
    hasRole,
    hasAnyRole,
    hasAllRoles,
    isOwner,
    canEdit,
    canDelete,
    canEditResource
  };
}
