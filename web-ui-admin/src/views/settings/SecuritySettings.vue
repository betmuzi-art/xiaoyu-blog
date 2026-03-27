<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getSysConfig, saveSysConfig } from '@/api/settings'
import { ElMessage } from '@/utils/element-plus'

const loading = ref(false)
const saving = ref(false)

const form = ref({
  maxLoginAttempts: '5',
  lockTime: '30',
  maxIpAttempts: '20',
  ipLockTime: '60',
  captchaEnabled: 'true',
  passwordMinLength: '6',
  registerEnabled: 'true',
  jwtExpiration: '86400000',
  sensitiveWords: '',
  sensitiveWordsAutoReplace: 'false',
  sensitiveWordsReplaceChar: '*',
})

async function loadConfig() {
  loading.value = true
  try {
    const res = await getSysConfig('security')
    const data = res.data || {}
    form.value = {
      maxLoginAttempts: data.maxLoginAttempts || '5',
      lockTime: data.lockTime || '30',
      maxIpAttempts: data.maxIpAttempts || '20',
      ipLockTime: data.ipLockTime || '60',
      captchaEnabled: data.captchaEnabled || 'true',
      passwordMinLength: data.passwordMinLength || '6',
      registerEnabled: data.registerEnabled || 'true',
      jwtExpiration: data.jwtExpiration || '86400000',
      sensitiveWords: data.sensitiveWords || '',
      sensitiveWordsAutoReplace: data.sensitiveWordsAutoReplace || 'false',
      sensitiveWordsReplaceChar: data.sensitiveWordsReplaceChar || '*',
    }
  } catch { /* 拦截器处理 */ }
  finally { loading.value = false }
}

async function handleSave() {
  saving.value = true
  try {
    await saveSysConfig('security', form.value)
    ElMessage.success('保存成功~')
  } catch { /* 拦截器处理 */ }
  finally { saving.value = false }
}

function msToHours(ms: string): string {
  const h = parseInt(ms) / 3600000
  return isNaN(h) ? '24' : h.toString()
}
function hoursToMs(h: string): string {
  const val = parseFloat(h) * 3600000
  return isNaN(val) ? '86400000' : val.toString()
}

onMounted(loadConfig)
</script>

<template>
  <div class="settings-page" v-loading="loading">
    <!-- 页面头部 - 固定不滚动 -->
    <div class="page-header">
      <div class="header-left">
        <span class="header-icon">🔐</span>
        <div>
          <h3>安全设置</h3>
          <p class="page-desc">配置登录安全策略、密码规则和访问控制</p>
        </div>
      </div>
      <button class="save-btn" :disabled="saving" @click="handleSave">
        {{ saving ? '保存中...' : '保存设置' }}
      </button>
    </div>

    <!-- 可滚动内容区 -->
    <div class="page-body">

    <!-- 登录保护 -->
    <div class="form-card">
      <div class="card-header">
        <div class="card-title">
          <span class="title-icon">🛡️</span>
          登录保护
        </div>
        <span class="header-badge">防暴力破解</span>
      </div>
      <div class="card-body">
        <div class="form-row">
          <div class="form-group">
            <label>用户最大登录尝试次数</label>
            <el-input-number v-model.number="(form as any).maxLoginAttempts" :min="1" :max="50" controls-position="right" style="width: 100%" />
            <span class="form-hint">超过此次数后账号将被临时锁定</span>
          </div>
          <div class="form-group">
            <label>账号锁定时间（分钟）</label>
            <el-input-number v-model.number="(form as any).lockTime" :min="1" :max="1440" controls-position="right" style="width: 100%" />
          </div>
        </div>
        <div class="form-row">
          <div class="form-group">
            <label>IP 最大尝试次数</label>
            <el-input-number v-model.number="(form as any).maxIpAttempts" :min="1" :max="200" controls-position="right" style="width: 100%" />
            <span class="form-hint">同一 IP 超过此次数将被限制</span>
          </div>
          <div class="form-group">
            <label>IP 锁定时间（分钟）</label>
            <el-input-number v-model.number="(form as any).ipLockTime" :min="1" :max="1440" controls-position="right" style="width: 100%" />
          </div>
        </div>
      </div>
    </div>

    <!-- 验证与密码 -->
    <div class="form-card">
      <div class="card-header">
        <div class="card-title">
          <span class="title-icon">🔑</span>
          验证与密码
        </div>
      </div>
      <div class="card-body">
        <div class="form-row">
          <div class="form-group">
            <label>登录验证码</label>
            <el-switch v-model="(form as any).captchaEnabled" active-value="true" inactive-value="false" />
            <span class="form-hint">开启后登录时需要输入图形验证码</span>
          </div>
          <div class="form-group">
            <label>密码最小长度</label>
            <el-input-number v-model.number="(form as any).passwordMinLength" :min="4" :max="32" controls-position="right" style="width: 100%" />
          </div>
        </div>
      </div>
    </div>

    <!-- 访问控制 -->
    <div class="form-card">
      <div class="card-header">
        <div class="card-title">
          <span class="title-icon">🚪</span>
          访问控制
        </div>
      </div>
      <div class="card-body">
        <div class="form-row">
          <div class="form-group">
            <label>开放注册</label>
            <el-switch v-model="(form as any).registerEnabled" active-value="true" inactive-value="false" />
            <span class="form-hint">关闭后新用户无法自行注册</span>
          </div>
          <div class="form-group">
            <label>Token 有效期（小时）</label>
            <el-input-number
              :model-value="Number(msToHours(form.jwtExpiration))"
              @update:model-value="(v: number) => form.jwtExpiration = hoursToMs(String(v))"
              :min="1" :max="720" controls-position="right" style="width: 100%"
            />
          </div>
        </div>
      </div>
    </div>

    <div class="form-card">
      <div class="card-header">
        <div class="card-title">
          <span class="title-icon">🧹</span>
          全局敏感词
        </div>
        <span class="header-badge">发布内容统一拦截</span>
      </div>
      <div class="card-body">
        <div class="form-row">
          <div class="form-group">
            <label>命中后自动替换</label>
            <el-switch v-model="(form as any).sensitiveWordsAutoReplace" active-value="true" inactive-value="false" />
            <span class="form-hint">开启后，命中敏感词的内容会按下方配置字符自动替换后保存；关闭时将直接拦截提交。</span>
          </div>
          <div class="form-group">
            <label>替换字符</label>
            <el-input
              v-model="form.sensitiveWordsReplaceChar"
              maxlength="1"
              clearable
              placeholder="默认 *"
              :disabled="form.sensitiveWordsAutoReplace !== 'true'"
            />
            <span class="form-hint">仅在开启自动替换时生效；留空时默认使用 *</span>
          </div>
        </div>

        <div class="form-group">
          <label>自定义敏感词列表</label>
          <el-input
            v-model="form.sensitiveWords"
            type="textarea"
            :rows="8"
            resize="vertical"
            placeholder="支持一行一个，也支持用逗号分隔，例如：违禁词A&#10;违禁词B&#10;违禁词C"
          />
          <span class="form-hint">该配置为全局生效，会作用到文章、评论、留言、弹幕、说说、专栏、标签和相册等内容提交；系统内置默认敏感词仍会保留。</span>
        </div>
      </div>
    </div>

    </div><!-- /page-body -->
  </div>
</template>

<style scoped>
.settings-page { display: flex; flex-direction: column; min-height: 100%; }

.page-header {
  display: flex; align-items: center; justify-content: space-between;
  flex-shrink: 0; padding-bottom: 20px;
}

.page-body {
  display: flex; flex-direction: column; gap: 20px;
  padding-bottom: 20px;
}
.header-left { display: flex; align-items: center; gap: 14px; }
.header-icon {
  width: 44px; height: 44px; border-radius: 12px; background: var(--brand-50);
  border: 1px solid var(--brand-200);
  display: flex; align-items: center; justify-content: center; font-size: 0;
  position: relative;
}
.header-icon::before {
  content: '';
  width: 16px;
  height: 16px;
  border-radius: 6px;
  border: 2px solid var(--brand-600);
}
.page-header h3 { font-size: 18px; font-weight: 700; color: var(--text-primary); margin: 0; }
.page-desc { font-size: 13px; color: var(--text-muted); margin-top: 2px; }

.save-btn {
  padding: 10px 24px; background: linear-gradient(135deg, var(--brand-500), var(--brand-600));
  border: 1px solid transparent; border-radius: 10px; color: white; font-weight: 600; font-size: 14px;
  cursor: pointer; transition: transform 0.2s, box-shadow 0.2s, filter 0.2s; white-space: nowrap;
  box-shadow: var(--shadow-soft);
}
.save-btn:hover { transform: translateY(-1px); box-shadow: var(--shadow-soft); filter: brightness(1.03); }
.save-btn:disabled { opacity: 0.5; cursor: not-allowed; transform: none; }

.form-card {
  background: var(--surface-1); border-radius: 24px; border: 1px solid var(--border-color); overflow: hidden;
}
.card-header {
  padding: 24px 28px; border-bottom: 1px solid var(--border-color);
  display: flex; justify-content: space-between; align-items: center;
}
.card-title {
  font-size: 16px; font-weight: 700; color: var(--text-primary);
  display: flex; align-items: center; gap: 10px;
}
.title-icon {
  width: 28px; height: 28px; border-radius: 8px;
  display: inline-flex; align-items: center; justify-content: center; font-size: 0;
  background: var(--surface-3) !important; position: relative;
}
.title-icon::before {
  content: '';
  width: 12px;
  height: 2px;
  border-radius: 999px;
  background: var(--text-muted);
}
.header-badge {
  font-size: 12px; color: var(--text-muted); background: var(--surface-2);
  padding: 4px 12px; border-radius: 10px;
}
.card-body { padding: 24px 28px; }

.form-row { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
.form-group { display: flex; flex-direction: column; gap: 6px; margin-bottom: 16px; }
.form-group label { font-size: 13px; font-weight: 600; color: var(--text-muted); }
.form-hint { font-size: 12px; color: var(--text-muted); }
</style>

