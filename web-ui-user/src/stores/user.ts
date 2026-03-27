import { ref, computed } from 'vue';
import { defineStore } from 'pinia';
import { getCurrentUser, login as loginApi, register as registerApi } from '@/api/auth/auth';
import { extractApiData } from '@/utils/api-helper';
import { getAuthToken, getAuthUserInfo, removeAuthUserInfo, setAuthToken, setAuthUserInfo } from '@/utils/auth-storage';
import { clearAppStorage } from '@/utils/storage';
import type { LoginForm, LoginResponse, RegisterForm, UserInfo } from '@/types';

const ALL_PERMISSION = '*:*:*';
const DEFAULT_ROLES = ['ROLE_USER'];

type AuthSessionPayload = Partial<UserInfo> & { token: string };

function normalizeRole(role: string): string {
    if (!role) {
        return role;
    }
    return role.startsWith('ROLE_') ? role : `ROLE_${role}`;
}

function normalizeRoles(roleList?: string[], fallback: string[] = DEFAULT_ROLES): string[] {
    const sourceRoles = roleList && roleList.length > 0 ? roleList : fallback;
    return sourceRoles.map(normalizeRole);
}

function normalizeUserInfo(source?: Partial<UserInfo> | null, fallback: UserInfo | null = null): UserInfo | null {
    const username = source?.username ?? fallback?.username;
    const nickname = source?.nickname ?? fallback?.nickname;
    const color = source?.avatarColor ?? source?.color ?? fallback?.avatarColor ?? fallback?.color;

    if (!username || !nickname || !color) {
        return fallback;
    }

    return {
        id: source?.id ?? fallback?.id,
        username,
        nickname,
        color,
        avatarUrl: source?.avatarUrl ?? fallback?.avatarUrl,
        avatarColor: source?.avatarColor ?? source?.color ?? fallback?.avatarColor ?? fallback?.color ?? color,
        signature: source?.signature ?? fallback?.signature,
        title: source?.title ?? fallback?.title,
        roles: normalizeRoles(source?.roles, fallback?.roles),
        permissions: source?.permissions ?? fallback?.permissions ?? []
    };
}

function readStoredUserInfo(): UserInfo | null {
    const parsed = getAuthUserInfo<Partial<UserInfo>>();
    if (!parsed) {
        return null;
    }

    const normalized = normalizeUserInfo(parsed);
    if (!normalized) {
        removeAuthUserInfo();
    }
    return normalized;
}

function matchPermission(userPerm: string, requiredPerm: string): boolean {
    if (userPerm === ALL_PERMISSION) {
        return true;
    }
    if (userPerm === requiredPerm) {
        return true;
    }
    if (userPerm.endsWith(':*')) {
        return requiredPerm.startsWith(userPerm.slice(0, -1));
    }
    return false;
}

export const useUserStore = defineStore('user', () => {
    const token = ref(getAuthToken() || '');
    const userInfo = ref<UserInfo | null>(readStoredUserInfo());

    const persistAuthState = () => {
        if (token.value) {
            setAuthToken(token.value);
        } else {
            setAuthToken('');
        }

        if (userInfo.value) {
            setAuthUserInfo(userInfo.value);
        } else {
            removeAuthUserInfo();
        }
    };

    const isLoggedIn = computed(() => !!token.value);
    const roles = computed(() => userInfo.value?.roles || []);
    const permissions = computed(() => userInfo.value?.permissions || []);

    const hasRole = (role: string): boolean => {
        const targetRole = normalizeRole(role);
        return roles.value.some(currentRole => normalizeRole(currentRole) === targetRole);
    };

    const hasAnyRole = (roleList: string[]): boolean => {
        return roleList.some(role => hasRole(role));
    };

    const hasAllRoles = (roleList: string[]): boolean => {
        return roleList.every(role => hasRole(role));
    };

    const isAdmin = computed(() => hasRole('ROLE_ADMIN'));
    const isModerator = computed(() => hasRole('ROLE_MODERATOR'));

    const hasPermission = (permissionCode: string): boolean => {
        if (isAdmin.value) {
            return true;
        }
        return permissions.value.some(permission => matchPermission(permission, permissionCode));
    };

    const hasAnyPermission = (permissionList: string[]): boolean => {
        if (isAdmin.value) {
            return true;
        }
        return permissionList.some(permissionCode => hasPermission(permissionCode));
    };

    const hasAllPermissions = (permissionList: string[]): boolean => {
        if (isAdmin.value) {
            return true;
        }
        return permissionList.every(permissionCode => hasPermission(permissionCode));
    };

    const setToken = (newToken: string) => {
        token.value = newToken;
        persistAuthState();
    };

    const setAuthSession = (payload: AuthSessionPayload) => {
        token.value = payload.token;
        userInfo.value = normalizeUserInfo(payload, userInfo.value);
        persistAuthState();
        return userInfo.value;
    };

    const fetchCurrentUser = async () => {
        const response = await getCurrentUser();
        const data = extractApiData(response);
        const normalizedUserInfo = normalizeUserInfo(data, userInfo.value);

        if (!normalizedUserInfo) {
            throw new Error('用户信息不完整，无法同步登录状态');
        }

        userInfo.value = normalizedUserInfo;
        persistAuthState();
        return normalizedUserInfo;
    };

    const login = async (form: LoginForm) => {
        const response = await loginApi(form);
        const data = extractApiData<LoginResponse>(response);

        setAuthSession({
            token: data.token,
            id: data.id,
            username: data.username,
            nickname: data.nickname,
            color: data.avatarColor || data.color,
            avatarUrl: data.avatarUrl,
            avatarColor: data.avatarColor || data.color,
            signature: data.signature,
            title: data.title,
            roles: data.roles || DEFAULT_ROLES,
            permissions: data.permissions || []
        });
    };

    const logout = async () => {
        try {
            const { logout: logoutApi } = await import('@/api/auth/auth');
            await logoutApi();
        } catch (error) {
            console.warn('[UserStore] 后端登出请求失败:', error);
        }

        token.value = '';
        userInfo.value = null;
        clearAppStorage();
    };

    const register = async (form: RegisterForm) => {
        return await registerApi(form);
    };

    const updateUserInfo = (info: Partial<UserInfo>) => {
        const normalizedUserInfo = normalizeUserInfo(info, userInfo.value);
        if (!normalizedUserInfo) {
            return;
        }

        userInfo.value = normalizedUserInfo;
        persistAuthState();
    };

    return {
        token,
        userInfo,
        isLoggedIn,
        roles,
        permissions,
        isAdmin,
        isModerator,
        hasRole,
        hasAnyRole,
        hasAllRoles,
        hasPermission,
        hasAnyPermission,
        hasAllPermissions,
        setToken,
        setAuthSession,
        fetchCurrentUser,
        login,
        logout,
        register,
        updateUserInfo
    };
});
