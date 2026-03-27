 <script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getSysConfig, saveSysConfig, uploadImage } from '@/api/settings'
import { ElMessage } from '@/utils/element-plus'
import { Loading, Plus } from '@element-plus/icons-vue'
import type { UploadProps, UploadRequestOptions } from 'element-plus'

const loading = ref(false)
const saving = ref(false)
const uploadingDefaultAvatar = ref(false)
const uploadingAdImage = ref(false)

const form = ref({
  themeColor: '#f43f5e',
  defaultAvatar: '',
  messageEnabled: 'true',
  chatEnabled: 'true',
  commentAudit: 'false',
  articleAudit: 'false',
  messageAudit: 'false',
  maxCommentLength: '500',
  maxMessageLength: '1000',
  showOnlineCount: 'true',
  enableDarkMode: 'true',
  watermarkEnabled: 'false',
  watermarkText: '',
  popupAdEnabled: 'false',
  popupAdTitle: '',
  popupAdContent: '',
  popupAdImage: '',
  popupAdLink: '',
  popupAdLinkText: '立即查看',
  popupAdBadgeText: '弹窗广告',
  popupAdConfirmText: '我知道了',
  popupAdCancelText: '稍后再说',
  popupAdDismissHours: '24',
})

const themePresets = [
  { color: '#f43f5e', name: '玫瑰红' },
  { color: '#3b82f6', name: '天空蓝' },
  { color: '#8b5cf6', name: '梦幻紫' },
  { color: '#10b981', name: '薄荷绿' },
  { color: '#f59e0b', name: '暖阳橙' },
  { color: '#ec4899', name: '樱花粉' },
]

function resolveErrorMessage(error: unknown, fallback: string): string {
  if (error instanceof Error && error.message) return error.message
  if (typeof error === 'string' && error.trim()) return error
  return fallback
}

async function loadConfig() {
  loading.value = true
  try {
    const res = await getSysConfig('frontend')
    const data = res.data || {}
    form.value = {
      themeColor: data.themeColor || '#f43f5e',
      defaultAvatar: data.defaultAvatar || '',
      messageEnabled: data.messageEnabled || 'true',
      chatEnabled: data.chatEnabled || 'true',
      commentAudit: data.commentAudit || 'false',
      articleAudit: data.articleAudit || 'false',
      messageAudit: data.messageAudit || 'false',
      maxCommentLength: data.maxCommentLength || '500',
      maxMessageLength: data.maxMessageLength || '1000',
      showOnlineCount: data.showOnlineCount || 'true',
      enableDarkMode: data.enableDarkMode || 'true',
      watermarkEnabled: data.watermarkEnabled || 'false',
      watermarkText: data.watermarkText || '',
      popupAdEnabled: data.popupAdEnabled || 'false',
      popupAdTitle: data.popupAdTitle || '',
      popupAdContent: data.popupAdContent || '',
      popupAdImage: data.popupAdImage || '',
      popupAdLink: data.popupAdLink || '',
      popupAdLinkText: data.popupAdLinkText || '立即查看',
      popupAdBadgeText: data.popupAdBadgeText || '弹窗广告',
      popupAdConfirmText: data.popupAdConfirmText || '我知道了',
      popupAdCancelText: data.popupAdCancelText || '稍后再说',
      popupAdDismissHours: data.popupAdDismissHours || '24',
    }
  } catch { /* 拦截器处理 */ }
  finally { loading.value = false }
}

async function handleSave() {
  saving.value = true
  try {
    await saveSysConfig('frontend', form.value)
    ElMessage.success('保存成功~')
  } catch { /* 拦截器处理 */ }
  finally { saving.value = false }
}

const beforeAdImageUpload: UploadProps['beforeUpload'] = (rawFile) => {
  const allowedTypes = ['image/jpeg', 'image/png', 'image/gif', 'image/svg+xml', 'image/webp']
  if (!allowedTypes.includes(rawFile.type)) {
    ElMessage.error('仅支持 JPG/PNG/GIF/SVG/WebP 格式')
    return false
  }
  if (rawFile.size > 2 * 1024 * 1024) {
    ElMessage.error('图片大小不能超过 2MB')
    return false
  }
  return true
}

async function handleDefaultAvatarUpload(options: UploadRequestOptions) {
  uploadingDefaultAvatar.value = true
  try {
    const res = await uploadImage(options.file)
    const url = res?.data?.url || res?.url
    if (url) {
      form.value.defaultAvatar = url
      ElMessage.success('默认头像上传成功')
    } else {
      ElMessage.error('上传失败，未获取到 URL')
    }
  } catch (error: unknown) {
    ElMessage.error(resolveErrorMessage(error, '默认头像上传失败'))
  } finally {
    uploadingDefaultAvatar.value = false
  }
}

function clearDefaultAvatar() {
  form.value.defaultAvatar = ''
}

async function handleAdImageUpload(options: UploadRequestOptions) {
  uploadingAdImage.value = true
  try {
    const res = await uploadImage(options.file)
    const url = res?.data?.url || res?.url
    if (url) {
      form.value.popupAdImage = url
      ElMessage.success('广告图片上传成功')
    } else {
      ElMessage.error('上传失败，未获取到 URL')
    }
  } catch (error: unknown) {
    ElMessage.error(resolveErrorMessage(error, '广告图片上传失败'))
  } finally {
    uploadingAdImage.value = false
  }
}

function clearAdImage() {
  form.value.popupAdImage = ''
}

onMounted(loadConfig)
</script>

<template>
  <div class="settings-page" v-loading="loading">
    <!-- 页面头部 - 固定不滚动 -->
    <div class="page-header">
      <div class="header-left">
        <span class="header-icon">🎨</span>
        <div>
          <h3>前端配置</h3>
          <p class="page-desc">配置前端展示效果、内容审核开关和功能控制</p>
        </div>
      </div>
      <button class="save-btn" :disabled="saving" @click="handleSave">
        {{ saving ? '保存中...' : '保存设置' }}
      </button>
    </div>

    <!-- 可滚动内容区 -->
    <div class="page-body">

    <!-- 主题外观 -->
    <div class="form-card">
      <div class="card-header">
        <div class="card-title">
          <span class="title-icon">🎭</span>
          主题外观
        </div>
      </div>
      <div class="card-body">
        <div class="form-group">
          <label>主题色</label>
          <div class="theme-presets">
            <div
              v-for="preset in themePresets"
              :key="preset.color"
              class="theme-dot"
              :class="{ selected: form.themeColor === preset.color }"
              :style="{ backgroundColor: preset.color }"
              :title="preset.name"
              @click="form.themeColor = preset.color"
            >
              <span v-if="form.themeColor === preset.color">✓</span>
            </div>
            <el-color-picker v-model="form.themeColor" size="small" />
          </div>
        </div>
        <div class="form-row">
          <div class="form-group">
            <label>暗黑模式</label>
            <el-switch v-model="(form as any).enableDarkMode" active-value="true" inactive-value="false" />
            <span class="form-hint">允许用户切换暗黑模式</span>
          </div>
          <div class="form-group">
            <label>默认头像</label>
            <div class="asset-upload-area">
              <div v-if="form.defaultAvatar" class="asset-preview asset-preview--avatar">
                <img :src="form.defaultAvatar" alt="默认头像" />
                <div class="asset-actions">
                  <button class="remove-asset-btn" @click="clearDefaultAvatar">🗑️ 移除</button>
                </div>
              </div>
              <el-upload
                v-else
                class="asset-uploader"
                :show-file-list="false"
                :before-upload="beforeAdImageUpload"
                :http-request="handleDefaultAvatarUpload"
                accept="image/*"
              >
                <div class="upload-trigger upload-trigger--avatar" :class="{ uploading: uploadingDefaultAvatar }">
                  <el-icon v-if="uploadingDefaultAvatar" class="is-loading" :size="28"><Loading /></el-icon>
                  <template v-else>
                    <el-icon :size="28"><Plus /></el-icon>
                    <span>点击上传默认头像</span>
                  </template>
                </div>
              </el-upload>
              <div class="form-hint">支持 JPG/PNG/GIF/SVG/WebP，大小不超过 2MB</div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 内容审核 -->
    <div class="form-card">
      <div class="card-header">
        <div class="card-title">
          <span class="title-icon">✅</span>
          内容审核
        </div>
        <span class="header-badge">审核开关</span>
      </div>
      <div class="card-body">
        <div class="form-row">
          <div class="form-group">
            <label>评论审核</label>
            <el-switch v-model="(form as any).commentAudit" active-value="true" inactive-value="false" />
            <span class="form-hint">开启后评论需管理员审核才能显示</span>
          </div>
          <div class="form-group">
            <label>文章审核</label>
            <el-switch v-model="(form as any).articleAudit" active-value="true" inactive-value="false" />
            <span class="form-hint">开启后文章需管理员审核才能发布</span>
          </div>
        </div>
        <div class="form-row">
          <div class="form-group">
            <label>留言审核</label>
            <el-switch v-model="(form as any).messageAudit" active-value="true" inactive-value="false" />
            <span class="form-hint">开启后留言需管理员审核才能显示</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 内容限制 -->
    <div class="form-card">
      <div class="card-header">
        <div class="card-title">
          <span class="title-icon">📏</span>
          内容限制
        </div>
      </div>
      <div class="card-body">
        <div class="form-row">
          <div class="form-group">
            <label>评论最大字数</label>
            <el-input-number v-model.number="(form as any).maxCommentLength" :min="50" :max="5000" :step="50" controls-position="right" style="width: 100%" />
          </div>
          <div class="form-group">
            <label>留言最大字数</label>
            <el-input-number v-model.number="(form as any).maxMessageLength" :min="50" :max="10000" :step="100" controls-position="right" style="width: 100%" />
          </div>
        </div>
      </div>
    </div>

    <!-- 功能开关 -->
    <div class="form-card">
      <div class="card-header">
        <div class="card-title">
          <span class="title-icon">🎛️</span>
          功能开关
        </div>
      </div>
      <div class="card-body">
        <div class="form-row">
          <div class="form-group">
            <label>留言功能</label>
            <el-switch v-model="(form as any).messageEnabled" active-value="true" inactive-value="false" />
            <span class="form-hint">关闭后前台隐藏留言入口，并禁止留言相关操作</span>
          </div>
          <div class="form-group">
            <label>即时通讯</label>
            <el-switch v-model="(form as any).chatEnabled" active-value="true" inactive-value="false" />
            <span class="form-hint">关闭后前台隐藏聊天入口，并禁止聊天相关操作</span>
          </div>
        </div>
        <div class="form-row">
          <div class="form-group">
            <label>显示在线人数</label>
            <el-switch v-model="(form as any).showOnlineCount" active-value="true" inactive-value="false" />
          </div>
          <div class="form-group">
            <label>页面水印</label>
            <el-switch v-model="(form as any).watermarkEnabled" active-value="true" inactive-value="false" />
          </div>
        </div>
        <div v-if="form.watermarkEnabled === 'true'" class="form-group">
          <label>水印文字</label>
          <el-input v-model="form.watermarkText" placeholder="如: BoardPro 内部使用" />
        </div>
      </div>
    </div>

    <div class="form-card">
      <div class="card-header">
        <div class="card-title">
          <span class="title-icon">📢</span>
          弹窗广告
        </div>
        <span class="header-badge">站点弹窗</span>
      </div>
      <div class="card-body">
        <div class="form-row">
          <div class="form-group">
            <label>启用弹窗广告</label>
            <el-switch v-model="(form as any).popupAdEnabled" active-value="true" inactive-value="false" />
            <span class="form-hint">开启后，前台普通页面会自动弹出广告弹窗</span>
          </div>
          <div class="form-group">
            <label>关闭免打扰时长（小时）</label>
            <el-input-number v-model.number="(form as any).popupAdDismissHours" :min="1" :max="720" :step="1" controls-position="right" style="width: 100%" />
            <span class="form-hint">用户关闭后，在该时长内不会再次弹出</span>
          </div>
        </div>

        <div v-if="form.popupAdEnabled === 'true'" class="popup-ad-settings">
          <div class="form-row">
            <div class="form-group">
              <label>广告标题</label>
              <el-input v-model="form.popupAdTitle" placeholder="如：限时活动上线啦" />
            </div>
            <div class="form-group">
              <label>主按钮文案</label>
              <el-input v-model="form.popupAdLinkText" placeholder="如：立即查看" />
            </div>
          </div>

          <div class="form-row">
            <div class="form-group">
              <label>角标文案</label>
              <el-input v-model="form.popupAdBadgeText" placeholder="如：活动推荐 / 站点通知" />
            </div>
            <div class="form-group">
              <label>确认文案（无跳转时）</label>
              <el-input v-model="form.popupAdConfirmText" placeholder="如：我知道了" />
            </div>
          </div>

          <div class="form-group">
            <label>取消文案</label>
            <el-input v-model="form.popupAdCancelText" placeholder="如：稍后再说" />
          </div>

          <div class="form-group">
            <label>广告文案</label>
            <el-input
              v-model="form.popupAdContent"
              type="textarea"
              :rows="4"
              placeholder="支持多行文本，建议写清活动亮点、福利或引导语"
            />
          </div>

          <div class="form-row">
            <div class="form-group">
              <label>广告图片</label>
              <div class="asset-upload-area">
                <div v-if="form.popupAdImage" class="asset-preview">
                  <img :src="form.popupAdImage" alt="广告图片" />
                  <div class="asset-actions">
                    <button class="remove-asset-btn" @click="clearAdImage">🗑️ 移除</button>
                  </div>
                </div>
                <el-upload
                  v-else
                  class="asset-uploader"
                  :show-file-list="false"
                  :before-upload="beforeAdImageUpload"
                  :http-request="handleAdImageUpload"
                  accept="image/*"
                >
                  <div class="upload-trigger" :class="{ uploading: uploadingAdImage }">
                    <el-icon v-if="uploadingAdImage" class="is-loading" :size="28"><Loading /></el-icon>
                    <template v-else>
                      <el-icon :size="28"><Plus /></el-icon>
                      <span>点击上传广告图片</span>
                    </template>
                  </div>
                </el-upload>
                <div class="form-hint">支持 JPG/PNG/GIF/SVG/WebP，大小不超过 2MB；不上传则前台显示默认占位样式</div>
              </div>
            </div>
            <div class="form-group">
              <label>跳转链接</label>
              <el-input v-model="form.popupAdLink" placeholder="支持站内路径 /blog/article/1 或完整链接 https://..." />
            </div>
          </div>

          <div class="form-hint">提示：广告内容、图片或链接任一变化后，用户下次进入站点会重新看到新的弹窗。</div>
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

/* 主题色选择 */
.theme-presets { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.theme-dot {
  width: 36px; height: 36px; border-radius: 50%; cursor: pointer;
  display: flex; align-items: center; justify-content: center;
  color: white; font-size: 14px; font-weight: 700;
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease; border: 3px solid transparent;
  box-shadow: var(--shadow-soft);
}
.theme-dot:hover { transform: scale(1.15); }
.theme-dot.selected { border-color: var(--text-primary); box-shadow: 0 0 0 2px var(--surface-1), 0 0 0 4px currentColor; }

.asset-upload-area {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.asset-preview {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 16px;
  border: 1px dashed var(--border-color);
  border-radius: 16px;
  background: var(--surface-2);
}

.asset-preview img {
  width: 100%;
  max-height: 200px;
  object-fit: cover;
  border-radius: 12px;
  border: 1px solid var(--border-color);
}

.asset-preview--avatar img {
  width: 96px;
  height: 96px;
  max-height: none;
  border-radius: 9999px;
  object-fit: cover;
}

.asset-actions {
  display: flex;
  justify-content: flex-end;
}

.remove-asset-btn {
  padding: 8px 12px;
  border: 1px solid var(--border-color);
  border-radius: 10px;
  background: var(--surface-1);
  color: var(--text-secondary);
  cursor: pointer;
  transition: all 0.2s ease;
}

.remove-asset-btn:hover {
  color: var(--danger-600, #dc2626);
  border-color: rgba(220, 38, 38, 0.25);
  background: rgba(220, 38, 38, 0.06);
}

.asset-uploader {
  width: 100%;
}

.asset-uploader :deep(.el-upload) {
  width: 100%;
}

.upload-trigger {
  width: 100%;
  min-height: 140px;
  border: 1px dashed var(--border-color);
  border-radius: 16px;
  background: var(--surface-2);
  color: var(--text-muted);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.upload-trigger--avatar {
  min-height: 120px;
}

.upload-trigger:hover {
  border-color: var(--brand-300);
  background: var(--brand-50);
  color: var(--brand-600);
}

.upload-trigger.uploading {
  cursor: progress;
}

@media (max-width: 768px) {
  .asset-preview img {
    max-height: 160px;
  }
}
</style>

