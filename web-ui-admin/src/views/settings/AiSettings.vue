<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { getSysConfig, saveSysConfig } from '@/api/settings'
import { getAiStatus, testAi } from '@/api/ai'
import type { AiStatus, AiTestResponse } from '@/api/ai'
import { ElMessage } from '@/utils/element-plus'
import {
  Activity,
  Bot,
  Cpu,
  Eye,
  EyeOff,
  Gauge,
  KeyRound,
  MessageSquareText,
  PenLine,
  PlugZap,
  Quote,
  Search,
  ShieldCheck,
  Sparkles,
} from 'lucide-vue-next'

const loading = ref(false)
const saving = ref(false)
const testing = ref(false)

// 状态卡片
const statusLoading = ref(false)
const status = ref<AiStatus | null>(null)

// 连通性测试结果
const testResult = ref<AiTestResponse | null>(null)

// 配置表单（sys_config 全部为字符串）
const form = ref({
  enabled: 'false',
  provider: 'deepseek',
  baseUrl: 'https://api.deepseek.com/v1',
  apiKey: '',
  model: 'deepseek-chat',
  embeddingModel: '',
  temperature: '0.7',
  maxTokens: '1024',
  timeoutSeconds: '60',
  ragTopK: '5',
  dailyQuotaPerUser: '100',
  summaryEnabled: 'true',
  writingAssistEnabled: 'true',
  ragEnabled: 'true',
  auditEnabled: 'false',
  auditMode: 'advisory',
  chatCompanionEnabled: 'false',
  chatCompanionName: '小羽',
  chatCompanionPrompt: '',
})

// 密钥可见性
const showApiKey = ref(false)

const statusTags = computed(() => {
  const data = status.value
  if (!data) return []
  return [
    { label: '总开关', value: data.enabled ? '已启用' : '已关闭', ok: !!data.enabled },
    { label: '密钥', value: data.configured ? '已配置' : '未配置', ok: !!data.configured },
    { label: '连通性', value: data.healthy ? '正常' : '异常', ok: !!data.healthy },
  ]
})

async function loadConfig() {
  loading.value = true
  try {
    const res = await getSysConfig('ai')
    const data = res.data || {}
    form.value = {
      enabled: data.enabled ?? 'false',
      provider: data.provider ?? 'deepseek',
      baseUrl: data.baseUrl ?? 'https://api.deepseek.com/v1',
      apiKey: data.apiKey ?? '',
      model: data.model ?? 'deepseek-chat',
      embeddingModel: data.embeddingModel ?? '',
      temperature: data.temperature ?? '0.7',
      maxTokens: data.maxTokens ?? '1024',
      timeoutSeconds: data.timeoutSeconds ?? '60',
      ragTopK: data.ragTopK ?? '5',
      dailyQuotaPerUser: data.dailyQuotaPerUser ?? '100',
      summaryEnabled: data.summaryEnabled ?? 'true',
      writingAssistEnabled: data.writingAssistEnabled ?? 'true',
      ragEnabled: data.ragEnabled ?? 'true',
      auditEnabled: data.auditEnabled ?? 'false',
      auditMode: data.auditMode ?? 'advisory',
      chatCompanionEnabled: data.chatCompanionEnabled ?? 'false',
      chatCompanionName: data.chatCompanionName ?? '小羽',
      chatCompanionPrompt: data.chatCompanionPrompt ?? '',
    }
  } catch { /* 拦截器处理 */ }
  finally { loading.value = false }
}

async function loadStatus() {
  statusLoading.value = true
  try {
    const res = await getAiStatus()
    status.value = res.data || null
  } catch { status.value = null }
  finally { statusLoading.value = false }
}

async function handleSave() {
  saving.value = true
  try {
    // apiKey 原样提交：后端识别脱敏值 sk-****abcd 并保留原值
    await saveSysConfig('ai', form.value)
    ElMessage.success('AI 配置已保存')
    // 配置变更后刷新状态
    testResult.value = null
    await loadStatus()
  } catch { /* 拦截器处理 */ }
  finally { saving.value = false }
}

async function handleTest() {
  testing.value = true
  testResult.value = null
  try {
    const res = await testAi()
    testResult.value = res.data || null
    ElMessage.success('测试完成')
  } catch { /* 拦截器处理 */ }
  finally { testing.value = false }
}

onMounted(() => {
  loadConfig()
  loadStatus()
})
</script>

<template>
  <div class="settings-page" v-loading="loading">
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="header-left">
        <span class="header-icon">
          <Sparkles :size="20" :stroke-width="1.8" />
        </span>
        <div>
          <h3>AI 配置</h3>
          <p class="page-desc">配置大模型供应商与五项 AI 能力的开关</p>
        </div>
      </div>
      <button class="save-btn" :disabled="saving" @click="handleSave">
        {{ saving ? '保存中...' : '保存设置' }}
      </button>
    </div>

    <!-- 可滚动内容区 -->
    <div class="page-body">

      <!-- 运行状态 -->
      <div class="form-card">
        <div class="card-header">
          <div class="card-title">
            <span class="title-icon"><Activity :size="16" :stroke-width="1.8" /></span>
            运行状态
          </div>
          <div class="card-actions">
            <el-button size="small" :loading="statusLoading" @click="loadStatus">刷新状态</el-button>
            <el-button size="small" type="primary" :loading="testing" @click="handleTest">测试连通性</el-button>
          </div>
        </div>
        <div class="card-body">
          <div class="status-grid">
            <div class="status-item">
              <span class="status-label">提供商</span>
              <span class="status-value">{{ status?.provider || '-' }}</span>
            </div>
            <div class="status-item">
              <span class="status-label">对话模型</span>
              <span class="status-value">{{ status?.model || '-' }}</span>
            </div>
            <div class="status-item">
              <span class="status-label">今日调用量</span>
              <span class="status-value">{{ status?.todayCalls ?? '-' }}</span>
            </div>
            <div class="status-item">
              <span class="status-label">向量模型</span>
              <span class="status-value">{{ status?.embeddingEnabled ? '已启用' : '未启用（RAG 走关键词检索）' }}</span>
            </div>
          </div>

          <div v-if="status" class="status-tags">
            <el-tag
              v-for="tag in statusTags"
              :key="tag.label"
              size="small"
              :type="tag.ok ? 'success' : 'info'"
              effect="light"
            >
              {{ tag.label }}：{{ tag.value }}
            </el-tag>
            <span v-if="status.message" class="status-message">{{ status.message }}</span>
          </div>

          <!-- 连通性测试结果 -->
          <div v-if="testResult" class="test-result">
            <div class="test-result__row">
              <span class="status-label">耗时</span>
              <span class="status-value">{{ testResult.elapsedMs != null ? `${testResult.elapsedMs} ms` : '-' }}</span>
            </div>
            <div class="test-result__row">
              <span class="status-label">模型</span>
              <span class="status-value">{{ testResult.model || '-' }}</span>
            </div>
            <div class="test-result__row test-result__row--wrap">
              <span class="status-label">消息</span>
              <span class="status-value">{{ testResult.message || '-' }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 总开关与供应商参数 -->
      <div class="form-card">
        <div class="card-header">
          <div class="card-title">
            <span class="title-icon"><Cpu :size="16" :stroke-width="1.8" /></span>
            总开关与供应商参数
          </div>
          <el-switch v-model="(form as any).enabled" active-value="true" inactive-value="false" />
        </div>
        <div class="card-body">
          <div class="form-group">
            <label>接口地址 baseUrl</label>
            <el-input v-model="form.baseUrl" placeholder="如: https://api.deepseek.com/v1" />
            <span class="form-hint">OpenAI 兼容端点，切换供应商只需改此处与模型名称</span>
          </div>
          <div class="form-group">
            <label>API 密钥</label>
            <el-input
              v-model="form.apiKey"
              :type="showApiKey ? 'text' : 'password'"
              placeholder="填写供应商的 API Key"
            >
              <template #suffix>
                <span class="toggle-eye" @click="showApiKey = !showApiKey">
                  <component :is="showApiKey ? EyeOff : Eye" :size="15" :stroke-width="1.8" />
                </span>
              </template>
            </el-input>
            <span class="form-hint">
              保存时原样提交；若读取到 <code>sk-****abcd</code> 形式的脱敏值，后端会自动保留原密钥
            </span>
          </div>
          <div class="form-row">
            <div class="form-group">
              <label>对话模型</label>
              <el-input v-model="form.model" placeholder="如: deepseek-chat" />
            </div>
            <div class="form-group">
              <label>向量模型</label>
              <el-input v-model="form.embeddingModel" placeholder="留空则站内问答降级为关键词检索" />
            </div>
          </div>
          <div class="form-row">
            <div class="form-group">
              <label>供应商标识</label>
              <el-input v-model="form.provider" placeholder="如: deepseek" />
              <span class="form-hint">仅用于展示与统计</span>
            </div>
            <div class="form-group">
              <label>采样温度</label>
              <el-input v-model="form.temperature" placeholder="如: 0.7" />
              <span class="form-hint">取值 0 ~ 2，越大越发散</span>
            </div>
          </div>
          <div class="form-row">
            <div class="form-group">
              <label>单次输出上限 maxTokens</label>
              <el-input v-model="form.maxTokens" placeholder="如: 1024" />
            </div>
            <div class="form-group">
              <label>请求超时（秒）</label>
              <el-input v-model="form.timeoutSeconds" placeholder="如: 60" />
            </div>
          </div>
          <div class="form-row">
            <div class="form-group">
              <label>检索片段数 ragTopK</label>
              <el-input v-model="form.ragTopK" placeholder="如: 5" />
              <span class="form-hint">站内问答每次检索的片段数量</span>
            </div>
            <div class="form-group">
              <label>每用户每日调用上限</label>
              <el-input v-model="form.dailyQuotaPerUser" placeholder="如: 100" />
              <span class="form-hint">超出后返回配额错误，避免费用失控</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 五项能力开关 -->
      <div class="form-card">
        <div class="card-header">
          <div class="card-title">
            <span class="title-icon"><Gauge :size="16" :stroke-width="1.8" /></span>
            能力开关
          </div>
        </div>
        <div class="card-body">
          <div class="switch-list">
            <div class="switch-item">
              <div class="switch-text">
                <span class="switch-name"><Quote :size="14" :stroke-width="1.8" /> 摘要与标签生成</span>
                <span class="form-hint">投稿页生成文章摘要、关键词与标签</span>
              </div>
              <el-switch v-model="(form as any).summaryEnabled" active-value="true" inactive-value="false" />
            </div>
            <div class="switch-item">
              <div class="switch-text">
                <span class="switch-name"><PenLine :size="14" :stroke-width="1.8" /> 写作助手</span>
                <span class="form-hint">续写、润色、改标题、缩写、扩写</span>
              </div>
              <el-switch v-model="(form as any).writingAssistEnabled" active-value="true" inactive-value="false" />
            </div>
            <div class="switch-item">
              <div class="switch-text">
                <span class="switch-name"><Search :size="14" :stroke-width="1.8" /> 站内问答</span>
                <span class="form-hint">基于已发布文章的悬浮问答入口</span>
              </div>
              <el-switch v-model="(form as any).ragEnabled" active-value="true" inactive-value="false" />
            </div>
            <div class="switch-item">
              <div class="switch-text">
                <span class="switch-name"><ShieldCheck :size="14" :stroke-width="1.8" /> 内容 AI 预审</span>
                <span class="form-hint">审核页展示合规初筛建议，不强制拦截</span>
              </div>
              <el-switch v-model="(form as any).auditEnabled" active-value="true" inactive-value="false" />
            </div>
            <div class="switch-item">
              <div class="switch-text">
                <span class="switch-name"><Bot :size="14" :stroke-width="1.8" /> 聊天伴侣</span>
                <span class="form-hint">聊天页顶部的 AI 助手会话</span>
              </div>
              <el-switch v-model="(form as any).chatCompanionEnabled" active-value="true" inactive-value="false" />
            </div>
          </div>
        </div>
      </div>

      <!-- 审核模式 -->
      <div class="form-card">
        <div class="card-header">
          <div class="card-title">
            <span class="title-icon"><KeyRound :size="16" :stroke-width="1.8" /></span>
            审核模式
          </div>
        </div>
        <div class="card-body">
          <el-radio-group v-model="form.auditMode" class="audit-mode-group">
            <el-radio value="advisory">仅提示（advisory）</el-radio>
            <el-radio value="strict">命中即拦截（strict）</el-radio>
          </el-radio-group>
          <p class="form-hint">
            仅提示模式不影响既有敏感词硬拦截；严格模式下 AI 判定命中即拦截，请谨慎开启
          </p>
        </div>
      </div>

      <!-- 聊天伴侣 -->
      <div class="form-card">
        <div class="card-header">
          <div class="card-title">
            <span class="title-icon"><MessageSquareText :size="16" :stroke-width="1.8" /></span>
            聊天伴侣
          </div>
        </div>
        <div class="card-body">
          <div class="form-group">
            <label>机器人昵称</label>
            <el-input v-model="form.chatCompanionName" placeholder="如: 小羽" />
          </div>
          <div class="form-group">
            <label>系统提示词</label>
            <el-input
              v-model="form.chatCompanionPrompt"
              type="textarea"
              :rows="6"
              placeholder="留空则使用内置默认提示词"
            />
            <span class="form-hint">定义机器人的身份、语气与回答边界，留空使用内置提示词</span>
          </div>
        </div>
      </div>

      <div class="page-footer-hint">
        <PlugZap :size="14" :stroke-width="1.8" />
        <span>修改配置后建议点击「测试连通性」确认密钥与端点可用</span>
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
  border: 1px solid var(--brand-200); color: var(--brand-600);
  display: flex; align-items: center; justify-content: center;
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
  display: flex; justify-content: space-between; align-items: center; gap: 12px;
}
.card-title {
  font-size: 16px; font-weight: 700; color: var(--text-primary);
  display: flex; align-items: center; gap: 10px;
}
.title-icon {
  width: 28px; height: 28px; border-radius: 8px;
  display: inline-flex; align-items: center; justify-content: center;
  background: var(--surface-3); color: var(--brand-600);
}
.card-actions { display: flex; align-items: center; gap: 8px; }
.card-body { padding: 24px 28px; }

.form-row { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
.form-group { display: flex; flex-direction: column; gap: 6px; margin-bottom: 16px; }
.form-group label { font-size: 13px; font-weight: 600; color: var(--text-muted); }
.form-hint { font-size: 12px; color: var(--text-muted); line-height: 1.5; }

.toggle-eye {
  cursor: pointer; user-select: none; display: inline-flex; align-items: center;
  color: var(--text-muted); transition: color 0.2s ease;
}
.toggle-eye:hover { color: var(--brand-600); }

.status-grid {
  display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px;
}
.status-item {
  display: flex; flex-direction: column; gap: 6px;
  padding: 14px 16px; border-radius: 14px;
  background: var(--surface-2); border: 1px solid var(--border-color);
}
.status-label { font-size: 12px; color: var(--text-muted); font-weight: 600; }
.status-value { font-size: 14px; color: var(--text-primary); font-weight: 600; word-break: break-word; }

.status-tags {
  display: flex; flex-wrap: wrap; align-items: center; gap: 8px; margin-top: 16px;
}
.status-message { font-size: 12px; color: var(--text-muted); }

.test-result {
  margin-top: 16px; padding: 14px 16px; border-radius: 14px;
  background: var(--surface-2); border: 1px solid var(--border-color);
  display: flex; flex-direction: column; gap: 8px;
}
.test-result__row { display: flex; align-items: baseline; gap: 12px; }
.test-result__row--wrap { align-items: flex-start; }
.test-result__row .status-label { min-width: 48px; }

.switch-list { display: flex; flex-direction: column; }
.switch-item {
  display: flex; align-items: center; justify-content: space-between; gap: 16px;
  padding: 14px 0; border-bottom: 1px solid var(--surface-3);
}
.switch-item:first-child { padding-top: 0; }
.switch-item:last-child { padding-bottom: 0; border-bottom: none; }
.switch-text { display: flex; flex-direction: column; gap: 4px; }
.switch-name {
  display: inline-flex; align-items: center; gap: 6px;
  font-size: 14px; font-weight: 600; color: var(--text-primary);
}
.switch-name svg { color: var(--brand-600); }

.audit-mode-group { display: flex; gap: 24px; margin-bottom: 10px; }

.page-footer-hint {
  display: flex; align-items: center; gap: 8px;
  font-size: 12px; color: var(--text-muted); padding: 0 4px;
}

code {
  background: var(--surface-3); padding: 1px 6px; border-radius: 4px;
  font-size: 12px; color: var(--brand-600);
}

@media (max-width: 900px) {
  .form-row { grid-template-columns: 1fr; }
  .status-grid { grid-template-columns: repeat(2, 1fr); }
  .card-header { flex-wrap: wrap; }
}
</style>
