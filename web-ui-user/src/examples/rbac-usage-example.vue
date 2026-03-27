<template>
  <div class="rbac-example">
    <h1>RBAC 权限控制使用示例</h1>

    <!-- ==================== 用户信息 ==================== -->
    <section class="section">
      <h2>当前用户信息</h2>
      <div v-if="userStore.isLoggedIn" class="user-card">
        <p><strong>用户名：</strong>{{ userStore.userInfo?.username }}</p>
        <p><strong>昵称：</strong>{{ userStore.userInfo?.nickname }}</p>
        <p><strong>角色：</strong></p>
        <ul>
          <li v-for="role in userStore.roles" :key="role">
            {{ formatRole(role) }} ({{ role }})
          </li>
        </ul>
        <p v-if="userStore.roles.length === 0" class="warning">
          ⚠️ 当前用户没有任何角色
        </p>
      </div>
      <div v-else class="warning">
        ⚠️ 未登录
      </div>
    </section>

    <!-- ==================== 角色判断方法 ==================== -->
    <section class="section">
      <h2>角色判断方法</h2>
      
      <div class="method-demo">
        <h3>1. isAdmin（是否是管理员）</h3>
        <p>结果：<span :class="userStore.isAdmin ? 'success' : 'error'">
          {{ userStore.isAdmin ? '✅ 是管理员' : '❌ 不是管理员' }}
        </span></p>
        <code>userStore.isAdmin</code>
      </div>

      <div class="method-demo">
        <h3>2. isModerator（是否是版主）</h3>
        <p>结果：<span :class="userStore.isModerator ? 'success' : 'error'">
          {{ userStore.isModerator ? '✅ 是版主' : '❌ 不是版主' }}
        </span></p>
        <code>userStore.isModerator</code>
      </div>

      <div class="method-demo">
        <h3>3. hasRole(role)（是否拥有指定角色）</h3>
        <p>检查 ROLE_ADMIN：<span :class="userStore.hasRole('ROLE_ADMIN') ? 'success' : 'error'">
          {{ userStore.hasRole('ROLE_ADMIN') ? '✅ 拥有' : '❌ 没有' }}
        </span></p>
        <code>userStore.hasRole('ROLE_ADMIN')</code>
      </div>

      <div class="method-demo">
        <h3>4. hasAnyRole(roles)（是否拥有任意一个角色）</h3>
        <p>检查 [ROLE_ADMIN, ROLE_MODERATOR]：
          <span :class="userStore.hasAnyRole(['ROLE_ADMIN', 'ROLE_MODERATOR']) ? 'success' : 'error'">
            {{ userStore.hasAnyRole(['ROLE_ADMIN', 'ROLE_MODERATOR']) ? '✅ 拥有' : '❌ 没有' }}
          </span>
        </p>
        <code>userStore.hasAnyRole(['ROLE_ADMIN', 'ROLE_MODERATOR'])</code>
      </div>

      <div class="method-demo">
        <h3>5. hasAllRoles(roles)（是否拥有所有角色）</h3>
        <p>检查 [ROLE_USER, ROLE_ADMIN]：
          <span :class="userStore.hasAllRoles(['ROLE_USER', 'ROLE_ADMIN']) ? 'success' : 'error'">
            {{ userStore.hasAllRoles(['ROLE_USER', 'ROLE_ADMIN']) ? '✅ 拥有' : '❌ 没有' }}
          </span>
        </p>
        <code>userStore.hasAllRoles(['ROLE_USER', 'ROLE_ADMIN'])</code>
      </div>
    </section>

    <!-- ==================== 条件渲染示例 ==================== -->
    <section class="section">
      <h2>条件渲染示例（v-if）</h2>

      <div class="demo-box">
        <h3>所有用户可见</h3>
        <p>这段内容所有人都可以看到</p>
      </div>

      <div v-if="userStore.isLoggedIn" class="demo-box success-box">
        <h3>✅ 仅登录用户可见</h3>
        <p>你好，{{ userStore.userInfo?.nickname }}！</p>
        <code>v-if="userStore.isLoggedIn"</code>
      </div>

      <div v-if="userStore.isAdmin" class="demo-box success-box">
        <h3>✅ 仅管理员可见</h3>
        <p>这是管理员专属内容</p>
        <code>v-if="userStore.isAdmin"</code>
      </div>

      <div v-if="userStore.isModerator" class="demo-box success-box">
        <h3>✅ 仅版主可见</h3>
        <p>这是版主专属内容</p>
        <code>v-if="userStore.isModerator"</code>
      </div>

      <div v-if="userStore.hasAnyRole(['ROLE_ADMIN', 'ROLE_MODERATOR'])" class="demo-box success-box">
        <h3>✅ 管理员或版主可见</h3>
        <p>这是管理员和版主都可以看到的内容</p>
        <code>v-if="userStore.hasAnyRole(['ROLE_ADMIN', 'ROLE_MODERATOR'])"</code>
      </div>
    </section>

    <!-- ==================== 按钮权限示例 ==================== -->
    <section class="section">
      <h2>按钮权限示例</h2>

      <div class="button-group">
        <!-- 所有用户可见 -->
        <button class="btn">所有用户可见</button>

        <!-- 仅登录用户可见 -->
        <button v-if="userStore.isLoggedIn" class="btn btn-primary">
          仅登录用户可见
        </button>

        <!-- 仅管理员可见 -->
        <button v-if="userStore.isAdmin" class="btn btn-danger">
          仅管理员可见
        </button>

        <!-- 管理员或版主可见 -->
        <button v-if="userStore.hasAnyRole(['ROLE_ADMIN', 'ROLE_MODERATOR'])" class="btn btn-warning">
          管理员或版主可见
        </button>
      </div>
    </section>

    <!-- ==================== 业务逻辑权限检查 ==================== -->
    <section class="section">
      <h2>业务逻辑权限检查</h2>

      <div class="demo-box">
        <h3>删除留言示例</h3>
        <button @click="handleDelete" class="btn btn-danger">删除留言</button>
        <p class="hint">点击按钮查看权限检查逻辑</p>
      </div>

      <div class="demo-box">
        <h3>审核内容示例</h3>
        <button @click="handleModerate" class="btn btn-warning">审核内容</button>
        <p class="hint">点击按钮查看权限检查逻辑</p>
      </div>
    </section>

    <!-- ==================== 路由跳转示例 ==================== -->
    <section class="section">
      <h2>路由跳转示例</h2>

      <div class="button-group">
        <button @click="goToHome" class="btn">首页（无需权限）</button>
        <button @click="goToProfile" class="btn btn-primary">个人中心（需要登录）</button>
        <button @click="goToAdmin" class="btn btn-danger">管理后台（需要管理员）</button>
        <button @click="goToModeration" class="btn btn-warning">内容审核（需要管理员或版主）</button>
      </div>
      <p class="hint">如果没有权限，会自动跳转到 403 页面</p>
    </section>

    <!-- ==================== 代码示例 ==================== -->
    <section class="section">
      <h2>代码示例</h2>

      <div class="code-example">
        <h3>1. 在模板中使用</h3>
        <pre><code>&lt;!-- 仅管理员可见 --&gt;
&lt;div v-if="userStore.isAdmin"&gt;
  管理员专属内容
&lt;/div&gt;

&lt;!-- 管理员或版主可见 --&gt;
&lt;button v-if="userStore.hasAnyRole(['ROLE_ADMIN', 'ROLE_MODERATOR'])"&gt;
  审核
&lt;/button&gt;</code></pre>
      </div>

      <div class="code-example">
        <h3>2. 在脚本中使用</h3>
        <pre><code>import { useUserStore } from '@/stores/user';

const userStore = useUserStore();

// 检查权限
if (!userStore.hasRole('ROLE_ADMIN')) {
  ElMessage.error('您没有权限执行此操作');
  return;
}

// 执行操作
await deleteMessage(messageId);</code></pre>
      </div>

      <div class="code-example">
        <h3>3. 路由配置</h3>
        <pre><code>{
  path: '/admin',
  name: 'Admin',
  component: () => import('@/views/Admin.vue'),
  meta: {
    title: '管理后台',
    requiresAuth: true,
    roles: ['ROLE_ADMIN'] // 仅管理员可访问
  }
}</code></pre>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { useUserStore } from '@/stores/user';
import { useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';

const userStore = useUserStore();
const router = useRouter();

/**
 * 格式化角色名称
 */
const formatRole = (role: string): string => {
  const roleMap: Record<string, string> = {
    'ROLE_USER': '普通用户',
    'ROLE_ADMIN': '管理员',
    'ROLE_MODERATOR': '版主',
    'ROLE_GUEST': '游客'
  };
  return roleMap[role] || role.replace('ROLE_', '');
};

/**
 * 删除留言（需要管理员或版主权限）
 */
const handleDelete = () => {
  // 检查权限
  if (!userStore.hasAnyRole(['ROLE_ADMIN', 'ROLE_MODERATOR'])) {
    ElMessage.error('您没有权限删除留言（需要管理员或版主角色）');
    return;
  }

  // 执行删除操作
  ElMessage.success('删除成功（这是一个示例）');
};

/**
 * 审核内容（需要管理员或版主权限）
 */
const handleModerate = () => {
  // 检查权限
  if (!userStore.hasAnyRole(['ROLE_ADMIN', 'ROLE_MODERATOR'])) {
    ElMessage.error('您没有权限审核内容（需要管理员或版主角色）');
    return;
  }

  // 执行审核操作
  ElMessage.success('审核成功（这是一个示例）');
};

/**
 * 跳转到首页
 */
const goToHome = () => {
  router.push('/');
};

/**
 * 跳转到个人中心
 */
const goToProfile = () => {
  router.push('/profile');
};

/**
 * 跳转到管理后台（需要管理员权限）
 */
const goToAdmin = () => {
  // 这里可以先检查权限，提供友好提示
  if (!userStore.isAdmin) {
    ElMessage.warning('您没有权限访问管理后台，即将跳转到 403 页面');
  }
  router.push('/admin');
};

/**
 * 跳转到内容审核（需要管理员或版主权限）
 */
const goToModeration = () => {
  if (!userStore.hasAnyRole(['ROLE_ADMIN', 'ROLE_MODERATOR'])) {
    ElMessage.warning('您没有权限访问内容审核，即将跳转到 403 页面');
  }
  router.push('/moderation');
};
</script>

<style scoped>
.rbac-example {
  max-width: 1200px;
  margin: 0 auto;
  padding: 2rem;
}

h1 {
  font-size: 2rem;
  font-weight: 700;
  color: #1f2937;
  margin-bottom: 2rem;
}

.section {
  background: white;
  border-radius: 12px;
  padding: 2rem;
  margin-bottom: 2rem;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

h2 {
  font-size: 1.5rem;
  font-weight: 600;
  color: #374151;
  margin-bottom: 1.5rem;
  border-bottom: 2px solid #e5e7eb;
  padding-bottom: 0.5rem;
}

h3 {
  font-size: 1.125rem;
  font-weight: 600;
  color: #4b5563;
  margin-bottom: 0.75rem;
}

/* 用户卡片 */
.user-card {
  background: #f9fafb;
  border-radius: 8px;
  padding: 1.5rem;
  border-left: 4px solid #3b82f6;
}

.user-card p {
  margin: 0.5rem 0;
  color: #374151;
}

.user-card ul {
  margin: 0.5rem 0;
  padding-left: 1.5rem;
}

.user-card li {
  color: #6b7280;
  margin: 0.25rem 0;
}

/* 方法演示 */
.method-demo {
  background: #f9fafb;
  border-radius: 8px;
  padding: 1rem;
  margin-bottom: 1rem;
}

.method-demo p {
  margin: 0.5rem 0;
}

.method-demo code {
  display: block;
  background: #1f2937;
  color: #10b981;
  padding: 0.5rem;
  border-radius: 4px;
  font-family: 'Courier New', monospace;
  font-size: 0.875rem;
  margin-top: 0.5rem;
}

/* 演示盒子 */
.demo-box {
  background: #f9fafb;
  border-radius: 8px;
  padding: 1.5rem;
  margin-bottom: 1rem;
  border: 2px dashed #d1d5db;
}

.success-box {
  background: #ecfdf5;
  border-color: #10b981;
}

.demo-box code {
  display: inline-block;
  background: #1f2937;
  color: #10b981;
  padding: 0.25rem 0.5rem;
  border-radius: 4px;
  font-family: 'Courier New', monospace;
  font-size: 0.75rem;
  margin-top: 0.5rem;
}

/* 按钮组 */
.button-group {
  display: flex;
  gap: 1rem;
  flex-wrap: wrap;
}

.btn {
  padding: 0.75rem 1.5rem;
  border: none;
  border-radius: 8px;
  font-size: 1rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s ease;
  background: #e5e7eb;
  color: #374151;
}

.btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.btn-primary {
  background: #3b82f6;
  color: white;
}

.btn-danger {
  background: #ef4444;
  color: white;
}

.btn-warning {
  background: #f59e0b;
  color: white;
}

/* 状态标签 */
.success {
  color: #10b981;
  font-weight: 600;
}

.error {
  color: #ef4444;
  font-weight: 600;
}

.warning {
  color: #f59e0b;
  font-weight: 600;
}

.hint {
  font-size: 0.875rem;
  color: #6b7280;
  margin-top: 0.5rem;
}

/* 代码示例 */
.code-example {
  margin-bottom: 1.5rem;
}

.code-example pre {
  background: #1f2937;
  color: #e5e7eb;
  padding: 1rem;
  border-radius: 8px;
  overflow-x: auto;
  margin-top: 0.5rem;
}

.code-example code {
  font-family: 'Courier New', monospace;
  font-size: 0.875rem;
  line-height: 1.6;
}
</style>
