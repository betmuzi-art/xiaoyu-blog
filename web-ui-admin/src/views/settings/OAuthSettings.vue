<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { getSysConfig, saveSysConfig } from '@/api/settings'
import { ElMessage } from '@/utils/element-plus'

const loading = ref(false)
const saving = ref(false)

// 各提供商的启用/禁用和密钥配置
const form = ref({
  qqEnabled: 'false',
  qqAppId: '',
  qqAppSecret: '',
  qqRedirectUri: '',
  wechatEnabled: 'false',
  wechatAppId: '',
  wechatAppSecret: '',
  wechatRedirectUri: '',
  wechatMpEnabled: 'false',
  wechatMpAppId: '',
  wechatMpAppSecret: '',
  wechatMpToken: '',
  emailEnabled: 'true',
  emailHost: '',
  emailPort: '465',
  emailUsername: '',
  emailPassword: '',
  emailFromName: '',
  emailSubject: '',
  emailTemplate: '',
})

// 密码可见性
const showQqSecret = ref(false)
const showWechatSecret = ref(false)
const showWechatMpSecret = ref(false)
const showEmailPassword = ref(false)

// 邮件模板预览：将占位符替换为示例值
const previewHtml = computed(() => {
  return form.value.emailTemplate
    .replace(/\{\{code\}\}/g, '886425')
    .replace(/\{\{expireMinutes\}\}/g, '5')
})

async function loadConfig() {
  loading.value = true
  try {
    const res = await getSysConfig('oauth')
    const data = res.data || {}
    form.value = {
      qqEnabled: data.qqEnabled || 'false',
      qqAppId: data.qqAppId || '',
      qqAppSecret: data.qqAppSecret || '',
      qqRedirectUri: data.qqRedirectUri || '',
      wechatEnabled: data.wechatEnabled || 'false',
      wechatAppId: data.wechatAppId || '',
      wechatAppSecret: data.wechatAppSecret || '',
      wechatRedirectUri: data.wechatRedirectUri || '',
      wechatMpEnabled: data.wechatMpEnabled || 'false',
      wechatMpAppId: data.wechatMpAppId || '',
      wechatMpAppSecret: data.wechatMpAppSecret || '',
      wechatMpToken: data.wechatMpToken || '',
      emailEnabled: data.emailEnabled || 'true',
      emailHost: data.emailHost || '',
      emailPort: data.emailPort || '465',
      emailUsername: data.emailUsername || '',
      emailPassword: data.emailPassword || '',
      emailFromName: data.emailFromName || '',
      emailSubject: data.emailSubject || '',
      emailTemplate: data.emailTemplate || '',
    }
  } catch { /* 拦截器处理 */ }
  finally { loading.value = false }
}

async function handleSave() {
  saving.value = true
  try {
    await saveSysConfig('oauth', form.value)
    ElMessage.success('保存成功~')
  } catch { /* 拦截器处理 */ }
  finally { saving.value = false }
}

onMounted(loadConfig)
</script>

<template>
  <div class="settings-page" v-loading="loading">
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="header-left">
        <span class="header-icon">🔗</span>
        <div>
          <h3>第三方登录配置</h3>
          <p class="page-desc">管理 QQ、微信、微信公众号和邮箱登录的接入配置</p>
        </div>
      </div>
      <button class="save-btn" :disabled="saving" @click="handleSave">
        {{ saving ? '保存中...' : '保存设置' }}
      </button>
    </div>

    <!-- 可滚动内容区 -->
    <div class="page-body">

      <!-- QQ 登录 -->
      <div class="form-card">
        <div class="card-header">
          <div class="card-title">
            <span class="title-icon">🐧</span>
            QQ 登录
          </div>
          <el-switch v-model="(form as any).qqEnabled" active-value="true" inactive-value="false" />
        </div>
        <div v-if="form.qqEnabled === 'true'" class="card-body">
          <div class="form-row">
            <div class="form-group">
              <label>App ID</label>
              <el-input v-model="form.qqAppId" placeholder="QQ 互联平台的 App ID" />
            </div>
            <div class="form-group">
              <label>App Secret</label>
              <el-input
                v-model="form.qqAppSecret"
                :type="showQqSecret ? 'text' : 'password'"
                placeholder="QQ 互联平台的 App Secret"
              >
                <template #suffix>
                  <span class="toggle-eye" @click="showQqSecret = !showQqSecret">
                    {{ showQqSecret ? '🙈' : '👁️' }}
                  </span>
                </template>
              </el-input>
            </div>
          </div>
          <div class="form-group">
            <label>回调地址</label>
            <el-input v-model="form.qqRedirectUri" placeholder="如: https://yourdomain.com/api/auth/oauth/qq/callback" />
            <span class="form-hint">需与 QQ 互联平台配置的回调地址一致</span>
          </div>
        </div>
      </div>

      <!-- 微信登录 -->
      <div class="form-card">
        <div class="card-header">
          <div class="card-title">
            <span class="title-icon">💬</span>
            微信登录
          </div>
          <el-switch v-model="(form as any).wechatEnabled" active-value="true" inactive-value="false" />
        </div>
        <div v-if="form.wechatEnabled === 'true'" class="card-body">
          <div class="form-row">
            <div class="form-group">
              <label>App ID</label>
              <el-input v-model="form.wechatAppId" placeholder="微信开放平台的 App ID" />
            </div>
            <div class="form-group">
              <label>App Secret</label>
              <el-input
                v-model="form.wechatAppSecret"
                :type="showWechatSecret ? 'text' : 'password'"
                placeholder="微信开放平台的 App Secret"
              >
                <template #suffix>
                  <span class="toggle-eye" @click="showWechatSecret = !showWechatSecret">
                    {{ showWechatSecret ? '🙈' : '👁️' }}
                  </span>
                </template>
              </el-input>
            </div>
          </div>
          <div class="form-group">
            <label>回调地址</label>
            <el-input v-model="form.wechatRedirectUri" placeholder="如: https://yourdomain.com/api/auth/oauth/wechat/callback" />
            <span class="form-hint">需与微信开放平台配置的授权回调域一致</span>
          </div>
        </div>
      </div>

      <!-- 微信公众号 -->
      <div class="form-card">
        <div class="card-header">
          <div class="card-title">
            <span class="title-icon">📱</span>
            微信公众号登录
          </div>
          <el-switch v-model="(form as any).wechatMpEnabled" active-value="true" inactive-value="false" />
        </div>
        <div v-if="form.wechatMpEnabled === 'true'" class="card-body">
          <div class="form-row">
            <div class="form-group">
              <label>App ID</label>
              <el-input v-model="form.wechatMpAppId" placeholder="公众号的 App ID" />
            </div>
            <div class="form-group">
              <label>App Secret</label>
              <el-input
                v-model="form.wechatMpAppSecret"
                :type="showWechatMpSecret ? 'text' : 'password'"
                placeholder="公众号的 App Secret"
              >
                <template #suffix>
                  <span class="toggle-eye" @click="showWechatMpSecret = !showWechatMpSecret">
                    {{ showWechatMpSecret ? '🙈' : '👁️' }}
                  </span>
                </template>
              </el-input>
            </div>
          </div>
          <div class="form-group">
            <label>服务器 Token</label>
            <el-input v-model="form.wechatMpToken" placeholder="公众号后台配置的 Token" />
            <span class="form-hint">用于验证微信服务器推送消息的签名</span>
          </div>
        </div>
      </div>

      <!-- 邮箱登录 -->
      <div class="form-card">
        <div class="card-header">
          <div class="card-title">
            <span class="title-icon">📧</span>
            邮箱验证码登录
          </div>
          <el-switch v-model="(form as any).emailEnabled" active-value="true" inactive-value="false" />
        </div>
        <div v-if="form.emailEnabled === 'true'" class="card-body">
          <div class="form-row">
            <div class="form-group">
              <label>SMTP 服务器</label>
              <el-input v-model="form.emailHost" placeholder="如: smtp.qq.com" />
            </div>
            <div class="form-group">
              <label>端口</label>
              <el-input v-model="form.emailPort" placeholder="如: 465" />
            </div>
          </div>
          <div class="form-row">
            <div class="form-group">
              <label>发件邮箱</label>
              <el-input v-model="form.emailUsername" placeholder="用于发送验证码的邮箱地址" />
            </div>
            <div class="form-group">
              <label>邮箱密码/授权码</label>
              <el-input
                v-model="form.emailPassword"
                :type="showEmailPassword ? 'text' : 'password'"
                placeholder="邮箱密码或 SMTP 授权码"
              >
                <template #suffix>
                  <span class="toggle-eye" @click="showEmailPassword = !showEmailPassword">
                    {{ showEmailPassword ? '🙈' : '👁️' }}
                  </span>
                </template>
              </el-input>
            </div>
          </div>
          <div class="form-group">
            <label>发件人名称</label>
            <el-input v-model="form.emailFromName" placeholder="如: BoardPro 留言板" />
            <span class="form-hint">收件人看到的发件人显示名称</span>
          </div>
          <div class="form-group">
            <label>邮件主题</label>
            <el-input v-model="form.emailSubject" placeholder="如: 您的验证码（留空则使用默认主题）" />
            <span class="form-hint">验证码邮件的标题，留空默认为"验证码"</span>
          </div>
          <div class="form-group">
            <label>邮件 HTML 模板</label>
            <el-input
              v-model="form.emailTemplate"
              type="textarea"
              :rows="10"
              placeholder="留空使用内置默认模板。支持占位符：{{code}} = 验证码，{{expireMinutes}} = 有效期分钟数"
            />
            <span class="form-hint">
              自定义 HTML 邮件模板，支持占位符：<code>｛｛code｝｝</code> 验证码、<code>｛｛expireMinutes｝｝</code> 有效期分钟数。留空使用内置精美模板。
            </span>
          </div>
          <div v-if="form.emailTemplate" class="template-preview">
            <label class="preview-label">模板预览</label>
            <div class="preview-frame" v-html="previewHtml"></div>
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
.card-body { padding: 24px 28px; }

.form-row { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
.form-group { display: flex; flex-direction: column; gap: 6px; margin-bottom: 16px; }
.form-group label { font-size: 13px; font-weight: 600; color: var(--text-muted); }
.form-hint { font-size: 12px; color: var(--text-muted); }

.toggle-eye {
  cursor: pointer; user-select: none; font-size: 14px;
}

.template-preview { margin-top: 4px; }
.preview-label {
  display: block; font-size: 13px; font-weight: 600; color: var(--text-regular); margin-bottom: 8px;
}
.preview-frame {
  border: 1px solid var(--border-color); border-radius: 12px; padding: 16px;
  background: var(--surface-2); max-height: 400px; overflow: auto;
}

code {
  background: var(--surface-3); padding: 1px 6px; border-radius: 4px;
  font-size: 12px; color: var(--brand-600);
}
</style>

