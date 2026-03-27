<script setup lang="ts">
import { ref, onMounted } from 'vue'
import {
  getWalletList, getCurrencyTypes, getWalletTransactions,
  adjustWalletBalance, getWalletStats,
  createCurrencyType, updateCurrencyType, deleteCurrencyType,
  initAllUserWallets,
  type WalletVO, type CurrencyTypeVO, type TransactionVO, type WalletStatsVO
} from '@/api/wallet'
import { ElMessage, ElMessageBox } from '@/utils/element-plus'
import { uploadImage } from '@/api/settings'
import { useDictStore } from '@/stores/dict'

const dictStore = useDictStore()

// ==================== 统计 ====================
const stats = ref<WalletStatsVO>({ walletCount: 0, transactionCount: 0, currencyCount: 0 })

async function loadStats() {
  try {
    const res = await getWalletStats()
    stats.value = res.data
  } catch { /* */ }
}

// ==================== 货币类型 ====================
const currencyOptions = ref<CurrencyTypeVO[]>([])

async function loadCurrencyTypes() {
  try {
    const res = await getCurrencyTypes()
    currencyOptions.value = res.data || []
  } catch { /* */ }
}

// ==================== 标签页切换 ====================
const activeTab = ref('wallets')

// ==================== 钱包列表 ====================
const walletLoading = ref(false)
const walletList = ref<WalletVO[]>([])
const walletTotal = ref(0)
const walletPage = ref(1)
const walletPageSize = ref(dictStore.pageSizeDefault)
const walletKeyword = ref('')
const walletCurrencyFilter = ref<number | undefined>(undefined)

async function loadWallets() {
  walletLoading.value = true
  try {
    const res = await getWalletList({
      page: walletPage.value, pageSize: walletPageSize.value,
      keyword: walletKeyword.value || undefined,
      currencyId: walletCurrencyFilter.value,
    })
    walletList.value = res.data?.records || []
    walletTotal.value = res.data?.total || 0
  } catch { /* */ }
  finally { walletLoading.value = false }
}

function handleWalletSearch() { walletPage.value = 1; loadWallets() }
function handleWalletPageChange(val: number) { walletPage.value = val; loadWallets() }

// ==================== 交易记录 ====================
const txLoading = ref(false)
const txList = ref<TransactionVO[]>([])
const txTotal = ref(0)
const txPage = ref(1)
const txPageSize = ref(dictStore.pageSizeDefault)
const txKeyword = ref('')
const txCurrencyFilter = ref<number | undefined>(undefined)
const txTypeFilter = ref('')

async function loadTransactions() {
  txLoading.value = true
  try {
    const res = await getWalletTransactions({
      page: txPage.value, pageSize: txPageSize.value,
      keyword: txKeyword.value || undefined,
      currencyId: txCurrencyFilter.value,
      transactionType: txTypeFilter.value || undefined,
    })
    txList.value = res.data?.records || []
    txTotal.value = res.data?.total || 0
  } catch { /* */ }
  finally { txLoading.value = false }
}

function handleTxSearch() { txPage.value = 1; loadTransactions() }
function handleTxPageChange(val: number) { txPage.value = val; loadTransactions() }

// ==================== 调整余额弹窗 ====================
const adjustVisible = ref(false)
const adjustLoading = ref(false)
const adjustForm = ref({
  userId: 0,
  currencyId: 0,
  nickname: '',
  currencyName: '',
  type: 'add' as 'add' | 'deduct',
  amount: '',
  remark: '',
})

function openAdjustDialog(wallet: WalletVO) {
  adjustForm.value = {
    userId: wallet.userId,
    currencyId: wallet.currencyId,
    nickname: wallet.nickname,
    currencyName: `${wallet.currencyIcon || '🪙'} ${wallet.currencyName}`,
    type: 'add',
    amount: '',
    remark: '',
  }
  adjustVisible.value = true
}

async function handleAdjustSubmit() {
  const amt = parseFloat(adjustForm.value.amount)
  if (isNaN(amt) || amt <= 0) {
    return ElMessage.warning('请输入有效的正数金额')
  }
  const finalAmount = adjustForm.value.type === 'deduct' ? -amt : amt
  const actionText = adjustForm.value.type === 'add' ? '充值' : '扣减'

  try {
    await ElMessageBox.confirm(
      `确定要为「${adjustForm.value.nickname}」${actionText} ${Math.abs(finalAmount)} ${adjustForm.value.currencyName} 吗？`,
      '确认操作 💰', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
    )
  } catch { return }

  adjustLoading.value = true
  try {
    await adjustWalletBalance({
      userId: adjustForm.value.userId,
      currencyId: adjustForm.value.currencyId,
      amount: finalAmount,
      remark: adjustForm.value.remark || `管理员${actionText}`,
    })
    ElMessage.success(`${actionText}成功~`)
    adjustVisible.value = false
    loadWallets()
    loadStats()
  } catch { /* */ }
  finally { adjustLoading.value = false }
}

// ==================== 工具函数 ====================
import { resolveColor } from '@/utils/color'

function getTxTypeLabel(type: string) {
  return dictStore.txTypeLabels[type] || type
}

function getTxTypeStyle(type: string) {
  if (type === 'INCOME') return { bg: 'rgba(15, 118, 110, 0.12)', color: 'var(--success-500)' }
  if (type === 'EXPENSE') return { bg: 'rgba(220, 38, 38, 0.12)', color: 'var(--danger-500)' }
  if (type === 'TRANSFER') return { bg: 'var(--brand-50)', color: 'var(--brand-600)' }
  return { bg: 'rgba(217, 119, 6, 0.14)', color: 'var(--warning-500)' }
}

function getSourceLabel(source: string) {
  return dictStore.txSourceLabels[source] || source
}

/** 判断 icon 是否为图片 URL */
function isIconUrl(icon?: string | null): boolean {
  if (!icon) return false
  return icon.startsWith('http') || icon.startsWith('/')
}

/** 上传货币图标图片 */
const iconUploading = ref(false)
const iconFileInput = ref<HTMLInputElement | null>(null)

function triggerIconUpload() {
  if (iconUploading.value) return
  iconFileInput.value?.click()
}

function handleIconUpload(e: Event) {
  const file = (e.target as HTMLInputElement).files?.[0]
  if (!file) return
  if (!file.type.startsWith('image/')) {
    ElMessage.warning('请选择图片文件')
    return
  }
  if (file.size > dictStore.maxUploadSize) {
    ElMessage.warning('图片大小不能超过 2MB')
    return
  }
  iconUploading.value = true
  uploadImage(file).then((res: any) => {
    currencyForm.value.icon = res.data?.url || res.url
    ElMessage.success('上传成功~')
  }).catch(() => {
    ElMessage.error('上传失败')
  }).finally(() => {
    iconUploading.value = false
    // 清空 input 以便重复选择同一文件
    ;(e.target as HTMLInputElement).value = ''
  })
}

function clearIconUrl() {
  currencyForm.value.icon = '🪙'
}

// ==================== 货币管理 ====================
const currencyDialogVisible = ref(false)
const currencyIsEdit = ref(false)
const currencyFormLoading = ref(false)
const currencyForm = ref<Partial<CurrencyTypeVO>>({
  code: '', name: '', icon: '🪙', color: '#f43f5e', description: '',
  initialAmount: 0, maxAmount: 99999, canTrade: true, canWithdraw: false,
  exchangeRate: 1, sortOrder: 0,
})

function openCreateCurrency() {
  currencyIsEdit.value = false
  currencyForm.value = {
    code: '', name: '', icon: '🪙', color: '#f43f5e', description: '',
    initialAmount: 0, maxAmount: 99999, canTrade: true, canWithdraw: false,
    exchangeRate: 1, sortOrder: 0,
  }
  currencyDialogVisible.value = true
}

function openEditCurrency(c: CurrencyTypeVO) {
  currencyIsEdit.value = true
  currencyForm.value = { ...c }
  currencyDialogVisible.value = true
}

async function handleCurrencySubmit() {
  if (!currencyForm.value.code?.trim()) return ElMessage.warning('请输入货币代码')
  if (!currencyForm.value.name?.trim()) return ElMessage.warning('请输入货币名称')

  currencyFormLoading.value = true
  try {
    if (currencyIsEdit.value && currencyForm.value.id) {
      await updateCurrencyType(currencyForm.value.id, currencyForm.value)
      ElMessage.success('更新成功~')
    } else {
      await createCurrencyType(currencyForm.value)
      ElMessage.success('创建成功~')
    }
    currencyDialogVisible.value = false
    loadCurrencyTypes()
    loadStats()
  } catch { /* */ }
  finally { currencyFormLoading.value = false }
}

async function handleDeleteCurrency(c: CurrencyTypeVO) {
  try {
    await ElMessageBox.confirm(
      `确定要删除货币「${c.icon || '🪙'} ${c.name}」吗？删除后不可恢复。`,
      '删除货币 ⚠️', { confirmButtonText: '确定删除', cancelButtonText: '取消', type: 'warning' }
    )
    await deleteCurrencyType(c.id)
    ElMessage.success('删除成功~')
    loadCurrencyTypes()
    loadStats()
  } catch { /* */ }
}

async function handleInitAllWallets() {
  try {
    await ElMessageBox.confirm(
      '将为所有用户补齐缺失的货币钱包，已有的不会重复创建。',
      '初始化钱包 👛', { confirmButtonText: '开始初始化', cancelButtonText: '取消', type: 'info' }
    )
    const res = await initAllUserWallets()
    const created = res.data?.created || 0
    ElMessage.success(`完成~ 新建了 ${created} 个钱包`)
    loadWallets()
    loadStats()
  } catch { /* */ }
}

// ==================== 初始化 ====================
onMounted(() => {
  loadStats()
  loadCurrencyTypes()
  loadWallets()
  loadTransactions()
})
</script>

<template>
  <div class="wallet-manage">
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="header-left">
        <span class="header-icon">💰</span>
        <div>
          <h3>钱包管理</h3>
          <p class="page-desc">管理用户钱包余额、查看交易记录、调整用户资产</p>
        </div>
      </div>
    </div>

    <!-- 可滚动内容区 -->
    <div class="page-body">

      <!-- 统计卡片 -->
      <div class="stats-row">
        <div class="stat-card">
          <div class="stat-icon stat-wallet">👛</div>
          <div class="stat-info">
            <div class="stat-value">{{ stats.walletCount }}</div>
            <div class="stat-label">钱包总数</div>
          </div>
        </div>
        <div class="stat-card">
          <div class="stat-icon stat-transaction">📊</div>
          <div class="stat-info">
            <div class="stat-value">{{ stats.transactionCount }}</div>
            <div class="stat-label">交易记录</div>
          </div>
        </div>
        <div class="stat-card">
          <div class="stat-icon stat-currency">🪙</div>
          <div class="stat-info">
            <div class="stat-value">{{ stats.currencyCount }}</div>
            <div class="stat-label">货币类型</div>
          </div>
        </div>
      </div>

      <!-- 标签页切换 -->
      <div class="tab-switch">
        <button :class="['tab-btn', { active: activeTab === 'wallets' }]" @click="activeTab = 'wallets'">
          👛 钱包余额
        </button>
        <button :class="['tab-btn', { active: activeTab === 'transactions' }]" @click="activeTab = 'transactions'">
          📊 交易记录
        </button>
        <button :class="['tab-btn', { active: activeTab === 'currencies' }]" @click="activeTab = 'currencies'">
          🪙 货币管理
        </button>
      </div>

      <!-- ========== 钱包余额 Tab ========== -->
      <template v-if="activeTab === 'wallets'">
        <div class="search-bar">
          <div class="search-inner">
            <span class="search-emoji">🔍</span>
            <input v-model="walletKeyword" placeholder="搜索用户名 / 昵称..." @keyup.enter="handleWalletSearch" />
            <button class="search-btn" @click="handleWalletSearch">搜索</button>
          </div>
          <el-select v-model="walletCurrencyFilter" placeholder="货币类型" clearable style="width: 150px" @change="handleWalletSearch">
            <el-option v-for="c in currencyOptions" :key="c.id" :label="c.name" :value="c.id">
              <span class="select-currency-item">
                <img v-if="isIconUrl(c.icon)" :src="c.icon" class="currency-img-sm" />
                <span v-else>{{ c.icon || '🪙' }}</span>
                {{ c.name }}
              </span>
            </el-option>
          </el-select>
        </div>

        <div class="table-card">
          <div class="card-header">
            <div class="card-title">
              <span class="title-icon">👛</span>
              钱包余额列表
            </div>
            <span class="total-badge">共 {{ walletTotal }} 条</span>
          </div>

          <el-table :data="walletList" v-loading="walletLoading" style="width:100%"
            :header-cell-style="{ background: 'var(--surface-2)', color: 'var(--text-muted)', fontWeight: 600, fontSize: '12px', borderBottom: '1px solid var(--border-color)' }">
            <el-table-column label="用户" min-width="180">
              <template #default="{ row }">
                <div class="user-cell">
                  <div class="user-avatar-sm" :style="{ backgroundColor: resolveColor(row.avatarColor) }">
                    {{ row.nickname?.charAt(0) || '?' }}
                  </div>
                  <div class="user-info">
                    <div class="user-name-text">{{ row.nickname }}</div>
                    <div class="user-sub-text">@{{ row.username }}</div>
                  </div>
                </div>
              </template>
            </el-table-column>

            <el-table-column label="货币" width="140">
              <template #default="{ row }">
                <span class="currency-tag">
                  <img v-if="isIconUrl(row.currencyIcon)" :src="row.currencyIcon" class="currency-img-sm" />
                  <span v-else>{{ row.currencyIcon || '🪙' }}</span>
                  {{ row.currencyName }}
                </span>
              </template>
            </el-table-column>

            <el-table-column label="余额" width="130" align="right">
              <template #default="{ row }">
                <span class="balance-text">{{ Number(row.balance).toFixed(2) }}</span>
              </template>
            </el-table-column>

            <el-table-column label="冻结" width="110" align="right">
              <template #default="{ row }">
                <span class="frozen-text">{{ Number(row.frozenAmount).toFixed(2) }}</span>
              </template>
            </el-table-column>

            <el-table-column label="累计收入" width="120" align="right">
              <template #default="{ row }">
                <span class="income-text">+{{ Number(row.totalIncome).toFixed(2) }}</span>
              </template>
            </el-table-column>

            <el-table-column label="累计支出" width="120" align="right">
              <template #default="{ row }">
                <span class="expense-text">-{{ Number(row.totalExpense).toFixed(2) }}</span>
              </template>
            </el-table-column>

            <el-table-column label="操作" width="100" align="center" fixed="right">
              <template #default="{ row }">
                <button class="action-btn edit" @click="openAdjustDialog(row)" title="调整余额">💰</button>
              </template>
            </el-table-column>
          </el-table>

          <div class="pagination-wrap">
            <el-pagination v-model:current-page="walletPage" :page-size="walletPageSize" :total="walletTotal"
              layout="total, prev, pager, next" @current-change="handleWalletPageChange" />
          </div>
        </div>
      </template>

      <!-- ========== 交易记录 Tab ========== -->
      <template v-if="activeTab === 'transactions'">
        <div class="search-bar">
          <div class="search-inner">
            <span class="search-emoji">🔍</span>
            <input v-model="txKeyword" placeholder="搜索用户名 / 昵称..." @keyup.enter="handleTxSearch" />
            <button class="search-btn" @click="handleTxSearch">搜索</button>
          </div>
          <el-select v-model="txCurrencyFilter" placeholder="货币类型" clearable style="width: 150px" @change="handleTxSearch">
            <el-option v-for="c in currencyOptions" :key="c.id" :label="c.name" :value="c.id">
              <span class="select-currency-item">
                <img v-if="isIconUrl(c.icon)" :src="c.icon" class="currency-img-sm" />
                <span v-else>{{ c.icon || '🪙' }}</span>
                {{ c.name }}
              </span>
            </el-option>
          </el-select>
          <el-select v-model="txTypeFilter" placeholder="交易类型" clearable style="width: 140px" @change="handleTxSearch">
            <el-option v-for="(label, code) in dictStore.txTypeLabels" :key="code" :label="label" :value="code" />
          </el-select>
        </div>

        <div class="table-card">
          <div class="card-header">
            <div class="card-title">
              <span class="title-icon tx-icon">📊</span>
              交易记录
            </div>
            <span class="total-badge">共 {{ txTotal }} 条</span>
          </div>

          <el-table :data="txList" v-loading="txLoading" style="width:100%"
            :header-cell-style="{ background: 'var(--surface-2)', color: 'var(--text-muted)', fontWeight: 600, fontSize: '12px', borderBottom: '1px solid var(--border-color)' }">
            <el-table-column label="ID" width="80" align="center">
              <template #default="{ row }">
                <span class="id-badge">#{{ row.id }}</span>
              </template>
            </el-table-column>

            <el-table-column label="用户" min-width="150">
              <template #default="{ row }">
                <div class="user-info-inline">
                  <span class="user-name-text">{{ row.nickname }}</span>
                  <span class="user-sub-text">@{{ row.username }}</span>
                </div>
              </template>
            </el-table-column>

            <el-table-column label="货币" width="120">
              <template #default="{ row }">
                <span class="currency-tag">
                  <img v-if="isIconUrl(row.currencyIcon)" :src="row.currencyIcon" class="currency-img-sm" />
                  <span v-else>{{ row.currencyIcon || '🪙' }}</span>
                  {{ row.currencyName }}
                </span>
              </template>
            </el-table-column>

            <el-table-column label="类型" width="110" align="center">
              <template #default="{ row }">
                <span class="type-tag" :style="{ background: getTxTypeStyle(row.transactionType).bg, color: getTxTypeStyle(row.transactionType).color }">
                  {{ getTxTypeLabel(row.transactionType) }}
                </span>
              </template>
            </el-table-column>

            <el-table-column label="金额" width="110" align="right">
              <template #default="{ row }">
                <span :class="['amount-text', row.transactionType === 'INCOME' ? 'positive' : 'negative']">
                  {{ row.transactionType === 'INCOME' ? '+' : '-' }}{{ Number(row.amount).toFixed(2) }}
                </span>
              </template>
            </el-table-column>

            <el-table-column label="变动前→后" width="160" align="center">
              <template #default="{ row }">
                <span class="balance-change">
                  {{ Number(row.balanceBefore).toFixed(2) }} → {{ Number(row.balanceAfter).toFixed(2) }}
                </span>
              </template>
            </el-table-column>

            <el-table-column label="来源" width="140">
              <template #default="{ row }">
                <span class="source-text">{{ getSourceLabel(row.source) }}</span>
              </template>
            </el-table-column>

            <el-table-column label="备注" min-width="120" show-overflow-tooltip>
              <template #default="{ row }">
                <span class="remark-text">{{ row.remark || '-' }}</span>
              </template>
            </el-table-column>

            <el-table-column label="时间" width="170">
              <template #default="{ row }">
                <span class="date-text">📅 {{ row.createTime?.replace('T', ' ')?.substring(0, 19) }}</span>
              </template>
            </el-table-column>
          </el-table>

          <div class="pagination-wrap">
            <el-pagination v-model:current-page="txPage" :page-size="txPageSize" :total="txTotal"
              layout="total, prev, pager, next" @current-change="handleTxPageChange" />
          </div>
        </div>
      </template>

      <!-- ========== 货币管理 Tab ========== -->
      <template v-if="activeTab === 'currencies'">
        <div class="search-bar">
          <div style="flex:1"></div>
          <button class="init-btn" @click="handleInitAllWallets">👛 补齐所有用户钱包</button>
          <button class="add-btn" @click="openCreateCurrency">➕ 新增货币</button>
        </div>

        <div class="table-card">
          <div class="card-header">
            <div class="card-title">
              <span class="title-icon currency-icon">🪙</span>
              货币类型列表
            </div>
            <span class="total-badge">共 {{ currencyOptions.length }} 种</span>
          </div>

          <el-table :data="currencyOptions" style="width:100%"
            :header-cell-style="{ background: 'var(--surface-2)', color: 'var(--text-muted)', fontWeight: 600, fontSize: '12px', borderBottom: '1px solid var(--border-color)' }">
            <el-table-column label="ID" width="72" align="center">
              <template #default="{ row }">
                <span class="id-badge">#{{ row.id }}</span>
              </template>
            </el-table-column>

            <el-table-column label="货币" min-width="180">
              <template #default="{ row }">
                <div class="currency-cell">
                  <span v-if="!isIconUrl(row.icon)" class="currency-icon-lg" :style="{ background: row.color + '20', color: row.color }">{{ row.icon || '🪙' }}</span>
                  <img v-else :src="row.icon" class="currency-img-lg" />
                  <div>
                    <div class="user-name-text">{{ row.name }}</div>
                    <div class="user-sub-text">{{ row.code }}</div>
                  </div>
                </div>
              </template>
            </el-table-column>

            <el-table-column label="描述" min-width="160" show-overflow-tooltip>
              <template #default="{ row }">
                <span class="remark-text">{{ row.description || '-' }}</span>
              </template>
            </el-table-column>

            <el-table-column label="初始金额" width="110" align="right">
              <template #default="{ row }">
                <span class="balance-text" style="font-size:13px">{{ row.initialAmount }}</span>
              </template>
            </el-table-column>

            <el-table-column label="最大持有" width="110" align="right">
              <template #default="{ row }">
                <span class="frozen-text">{{ row.maxAmount }}</span>
              </template>
            </el-table-column>

            <el-table-column label="兑换比率" width="100" align="center">
              <template #default="{ row }">
                <span class="frozen-text">{{ row.exchangeRate }}</span>
              </template>
            </el-table-column>

            <el-table-column label="可交易" width="80" align="center">
              <template #default="{ row }">
                <span>{{ row.canTrade ? '✅' : '❌' }}</span>
              </template>
            </el-table-column>

            <el-table-column label="状态" width="90" align="center">
              <template #default="{ row }">
                <span class="status-tag" :class="row.isActive ? 'active' : 'inactive'">
                  {{ row.isActive ? '✅ 启用' : '⏸️ 停用' }}
                </span>
              </template>
            </el-table-column>

            <el-table-column label="操作" width="100" align="center" fixed="right">
              <template #default="{ row }">
                <button class="action-btn edit" @click="openEditCurrency(row)" title="编辑">✏️</button>
                <button class="action-btn danger" @click="handleDeleteCurrency(row)" title="删除">🗑️</button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </template>

    </div><!-- /page-body -->

    <!-- 调整余额弹窗 -->
    <el-dialog v-model="adjustVisible" title="调整余额" width="460px" :close-on-click-modal="false" class="adjust-dialog">
      <div class="form-body">
        <div class="form-item">
          <label>用户</label>
          <input :value="adjustForm.nickname" disabled class="form-input" />
        </div>
        <div class="form-item">
          <label>货币</label>
          <input :value="adjustForm.currencyName" disabled class="form-input" />
        </div>
        <div class="form-item">
          <label>操作类型</label>
          <div class="type-select">
            <button :class="['type-option', { active: adjustForm.type === 'add' }]" @click="adjustForm.type = 'add'">
              ➕ 充值
            </button>
            <button :class="['type-option deduct', { active: adjustForm.type === 'deduct' }]" @click="adjustForm.type = 'deduct'">
              ➖ 扣减
            </button>
          </div>
        </div>
        <div class="form-item">
          <label>金额</label>
          <input v-model="adjustForm.amount" type="number" min="0" step="0.01" placeholder="请输入金额" class="form-input" />
        </div>
        <div class="form-item">
          <label>备注</label>
          <input v-model="adjustForm.remark" placeholder="可选，填写调整原因" class="form-input" />
        </div>
      </div>
      <template #footer>
        <button class="dialog-btn cancel" @click="adjustVisible = false">取消</button>
        <button class="dialog-btn confirm" :disabled="adjustLoading" @click="handleAdjustSubmit">
          {{ adjustLoading ? '提交中...' : '确定' }}
        </button>
      </template>
    </el-dialog>

    <!-- 货币创建/编辑弹窗 -->
    <el-dialog v-model="currencyDialogVisible" :title="currencyIsEdit ? '编辑货币' : '新增货币'" width="520px" :close-on-click-modal="false">
      <div class="form-body">
        <div class="form-row">
          <div class="form-item" style="flex:1">
            <label>货币代码</label>
            <input v-model="currencyForm.code" placeholder="如 GOLD、DIAMOND" class="form-input" :disabled="currencyIsEdit" />
          </div>
          <div class="form-item" style="flex:1">
            <label>货币名称</label>
            <input v-model="currencyForm.name" placeholder="如 金币、钻石" class="form-input" />
          </div>
        </div>
        <div class="form-row">
          <div class="form-item" style="flex:1">
            <label>图标</label>
            <div class="icon-uploader" @click="triggerIconUpload" :class="{ uploading: iconUploading }">
              <!-- 已有图片 -->
              <img v-if="isIconUrl(currencyForm.icon)" :src="currencyForm.icon" class="icon-uploader-img" />
              <!-- emoji -->
              <span v-else class="icon-uploader-emoji">{{ currencyForm.icon || '🪙' }}</span>
              <!-- hover 遮罩 -->
              <div class="icon-uploader-mask">
                <span v-if="iconUploading">上传中...</span>
                <span v-else>📷 更换</span>
              </div>
              <!-- 删除按钮（有图片时显示） -->
              <button v-if="isIconUrl(currencyForm.icon)" class="icon-delete-btn" @click.stop="clearIconUrl" title="删除图片">✕</button>
              <input ref="iconFileInput" type="file" accept="image/*" hidden @change="handleIconUpload" :disabled="iconUploading" />
            </div>
            <input v-model="currencyForm.icon" placeholder="输入 emoji 或图片URL" class="form-input" style="margin-top:8px;font-size:12px" />
          </div>
          <div class="form-item" style="flex:1">
            <label>颜色</label>
            <div class="color-input-wrap">
              <input v-model="currencyForm.color" placeholder="#f43f5e" class="form-input" />
              <span class="color-preview" :style="{ background: currencyForm.color }"></span>
            </div>
          </div>
        </div>
        <div class="form-item">
          <label>描述</label>
          <input v-model="currencyForm.description" placeholder="货币用途说明" class="form-input" />
        </div>
        <div class="form-row">
          <div class="form-item" style="flex:1">
            <label>初始金额</label>
            <input v-model.number="currencyForm.initialAmount" type="number" min="0" class="form-input" />
          </div>
          <div class="form-item" style="flex:1">
            <label>最大持有量</label>
            <input v-model.number="currencyForm.maxAmount" type="number" min="0" class="form-input" />
          </div>
          <div class="form-item" style="flex:1">
            <label>兑换比率</label>
            <input v-model.number="currencyForm.exchangeRate" type="number" min="0" step="0.01" class="form-input" />
          </div>
        </div>
        <div class="form-row">
          <div class="form-item" style="flex:1">
            <label>排序</label>
            <input v-model.number="currencyForm.sortOrder" type="number" min="0" class="form-input" />
          </div>
          <div class="form-item" style="flex:1">
            <label>属性</label>
            <div class="toggle-row">
              <label class="toggle-label">
                <input type="checkbox" v-model="currencyForm.canTrade" /> 可交易
              </label>
              <label class="toggle-label">
                <input type="checkbox" v-model="currencyForm.canWithdraw" /> 可提现
              </label>
            </div>
          </div>
        </div>
      </div>
      <template #footer>
        <button class="dialog-btn cancel" @click="currencyDialogVisible = false">取消</button>
        <button class="dialog-btn confirm" :disabled="currencyFormLoading" @click="handleCurrencySubmit">
          {{ currencyFormLoading ? '提交中...' : '确定' }}
        </button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.wallet-manage { display: flex; flex-direction: column; min-height: 100%; }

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
  width: 48px; height: 48px; border-radius: 16px; background: rgba(217, 119, 6, 0.14);
  display: flex; align-items: center; justify-content: center; font-size: 22px;
  box-shadow: var(--shadow-soft);
}
.page-header h3 { font-size: 18px; font-weight: 700; color: var(--text-primary); margin: 0; }
.page-desc { font-size: 13px; color: var(--text-muted); margin-top: 2px; }

/* 统计卡片 */
.stats-row { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; }
.stat-card {
  background: var(--surface-1); border-radius: 20px; padding: 20px 24px;
  display: flex; align-items: center; gap: 16px;
  border: 1px solid var(--border-color); box-shadow: var(--shadow-soft); transition: transform 0.3s, border-color 0.3s, box-shadow 0.3s;
}
.stat-card:hover { transform: translateY(-2px); border-color: var(--border-strong); box-shadow: var(--shadow-medium); }
.stat-icon {
  width: 48px; height: 48px; border-radius: 16px;
  display: flex; align-items: center; justify-content: center; font-size: 22px; flex-shrink: 0;
}
.stat-icon.stat-wallet { background: rgba(244, 63, 94, 0.12); }
.stat-icon.stat-transaction { background: var(--brand-50); }
.stat-icon.stat-currency { background: rgba(15, 118, 110, 0.12); }
.stat-value { font-size: 24px; font-weight: 800; color: var(--text-primary); }
.stat-label { font-size: 13px; color: var(--text-muted); margin-top: 2px; }

/* 标签页切换 */
.tab-switch { display: flex; gap: 8px; }
.tab-btn {
  padding: 10px 24px; border: 1px solid var(--border-color); border-radius: 16px;
  background: var(--surface-1); font-size: 14px; font-weight: 600; color: var(--text-muted);
  cursor: pointer; transition: background-color 0.3s, border-color 0.3s, color 0.3s, box-shadow 0.3s;
}
.tab-btn:hover { border-color: var(--brand-200); color: var(--brand-600); background: var(--hover-bg); }
.tab-btn.active {
  background: linear-gradient(135deg, var(--brand-500), var(--brand-600)); color: #fff;
  border-color: var(--brand-500); box-shadow: var(--shadow-soft);
}

.title-icon.tx-icon { background: var(--brand-50) !important; }

/* 用户信息 */
.user-cell { display: flex; align-items: center; gap: 12px; }
.user-avatar-sm {
  width: 40px; height: 40px; border-radius: 14px;
  display: flex; align-items: center; justify-content: center;
  color: #fff; font-weight: 700; font-size: 15px;
  box-shadow: var(--shadow-soft); flex-shrink: 0; transition: transform 0.3s;
}
:deep(.el-table) tr:hover .user-avatar-sm { transform: scale(1.08) rotate(3deg); }
.user-info { min-width: 0; }
.user-name-text { font-weight: 600; color: var(--text-regular); font-size: 14px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.user-sub-text { font-size: 12px; color: var(--text-muted); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.user-info-inline { display: flex; flex-direction: column; gap: 2px; }

/* 数据展示 */
.currency-tag { font-size: 13px; color: var(--text-muted); font-weight: 500; }
.balance-text { font-size: 15px; font-weight: 800; color: var(--text-primary); font-family: 'SF Mono', 'Cascadia Code', monospace; }
.frozen-text { font-size: 13px; color: var(--text-muted); font-family: 'SF Mono', monospace; }
.income-text { font-size: 13px; color: var(--success-500); font-weight: 600; font-family: 'SF Mono', monospace; }
.expense-text { font-size: 13px; color: var(--danger-500); font-weight: 600; font-family: 'SF Mono', monospace; }

.type-tag {
  display: inline-block; padding: 4px 12px; border-radius: 20px;
  font-size: 12px; font-weight: 700; white-space: nowrap;
}

.amount-text { font-size: 14px; font-weight: 700; font-family: 'SF Mono', monospace; }
.amount-text.positive { color: var(--success-500); }
.amount-text.negative { color: var(--danger-500); }

.balance-change { font-size: 12px; color: var(--text-muted); font-family: 'SF Mono', monospace; }
.source-text { font-size: 13px; color: var(--text-muted); }
.remark-text { font-size: 13px; color: var(--text-muted); }
.date-text { font-size: 13px; color: var(--text-muted); }

.add-btn {
  padding: 10px 24px; background: linear-gradient(135deg, var(--brand-500), var(--brand-600));
  border: none; border-radius: 16px; color: white; font-weight: 600; font-size: 14px;
  cursor: pointer; transition: transform 0.3s, box-shadow 0.3s, filter 0.3s; white-space: nowrap;
}
.add-btn:hover { transform: translateY(-1px); box-shadow: var(--shadow-soft); }

.init-btn {
  padding: 10px 24px; background: var(--warning-500);
  border: none; border-radius: 16px; color: white; font-weight: 600; font-size: 14px;
  cursor: pointer; transition: transform 0.3s, box-shadow 0.3s, filter 0.3s; white-space: nowrap;
}
.init-btn:hover { transform: translateY(-1px); box-shadow: var(--shadow-soft); }

/* 货币管理 */
.title-icon.currency-icon { background: rgba(217, 119, 6, 0.14) !important; }
.currency-cell { display: flex; align-items: center; gap: 12px; }
.currency-icon-lg {
  width: 40px; height: 40px; border-radius: 14px;
  display: flex; align-items: center; justify-content: center;
  font-size: 20px; flex-shrink: 0;
}
/* 货币图标图片 */
.currency-img-sm {
  width: 18px; height: 18px; border-radius: 4px; object-fit: contain;
  vertical-align: middle; margin-right: 2px;
}
.currency-img-lg {
  width: 40px; height: 40px; border-radius: 14px; object-fit: contain;
  flex-shrink: 0; background: var(--surface-2); padding: 4px; box-sizing: border-box;
}

/* 图标上传器 */
.icon-uploader {
  width: 72px; height: 72px; border-radius: 18px; background: var(--surface-2);
  border: 2px dashed var(--border-color); display: flex; align-items: center; justify-content: center;
  cursor: pointer; position: relative; overflow: hidden; transition: border-color 0.3s, background-color 0.3s, box-shadow 0.3s, transform 0.3s;
}
.icon-uploader:hover { border-color: var(--brand-200); }
.icon-uploader:hover .icon-uploader-mask { opacity: 1; }
.icon-uploader.uploading { pointer-events: none; opacity: 0.7; }
.icon-uploader-img { width: 100%; height: 100%; object-fit: contain; border-radius: 16px; }
.icon-uploader-emoji { font-size: 32px; }
.icon-uploader-mask {
  position: absolute; inset: 0; background: var(--el-mask-color);
  display: flex; align-items: center; justify-content: center;
  color: white; font-size: 12px; font-weight: 600; opacity: 0;
  transition: opacity 0.2s; border-radius: 16px;
}
.icon-delete-btn {
  position: absolute; top: -2px; right: -2px; width: 22px; height: 22px;
  border: 2px solid var(--surface-1); background: var(--danger-500); color: #fff; border-radius: 50%;
  font-size: 11px; font-weight: 700; cursor: pointer; display: flex;
  align-items: center; justify-content: center; z-index: 2;
  transition: transform 0.2s, filter 0.2s; line-height: 1;
}
.icon-delete-btn:hover { filter: brightness(0.96); transform: scale(1.1); }

.select-currency-item {
  display: flex; align-items: center; gap: 6px;
}

.status-tag {
  display: inline-block; padding: 3px 10px; border-radius: 20px;
  font-size: 11px; font-weight: 700; white-space: nowrap;
}
.status-tag.active { background: rgba(15, 118, 110, 0.12); color: var(--success-500); }
.status-tag.inactive { background: var(--surface-2); color: var(--text-muted); }

.form-row { display: flex; gap: 14px; }
.color-input-wrap { position: relative; }
.color-preview {
  position: absolute; right: 10px; top: 50%; transform: translateY(-50%);
  width: 22px; height: 22px; border-radius: 8px; border: 1px solid var(--border-color); box-shadow: var(--shadow-soft);
  pointer-events: none;
}
.toggle-row { display: flex; gap: 16px; padding-top: 8px; }
.toggle-label {
  display: flex; align-items: center; gap: 6px;
  font-size: 13px; color: var(--text-regular); font-weight: 500; cursor: pointer;
}
.toggle-label input[type="checkbox"] {
  width: 16px; height: 16px; accent-color: var(--brand-500); cursor: pointer;
}

/* 弹窗表单 */
.form-body { display: flex; flex-direction: column; gap: 18px; padding: 8px 0; }
.form-item label {
  display: block; font-size: 13px; font-weight: 600; color: var(--text-regular); margin-bottom: 6px;
}
.form-input {
  width: 100%; padding: 10px 14px; border: 1px solid var(--border-color); border-radius: 12px;
  font-size: 14px; color: var(--text-regular); outline: none; transition: background-color 0.2s, border-color 0.2s, box-shadow 0.2s;
  box-sizing: border-box; background: var(--surface-2);
}
.form-input:focus { border-color: var(--brand-200); box-shadow: var(--focus-ring); background: var(--surface-1); }
.form-input:disabled { background: var(--surface-2); color: var(--text-muted); cursor: not-allowed; }

.type-select { display: flex; gap: 8px; }
.type-option {
  padding: 8px 20px; border: 1px solid var(--border-color); border-radius: 14px;
  background: var(--surface-1); font-size: 13px; font-weight: 600; color: var(--text-muted);
  cursor: pointer; transition: background-color 0.2s, border-color 0.2s, color 0.2s;
}
.type-option:hover { border-color: rgba(15, 118, 110, 0.24); color: var(--success-500); background: rgba(15, 118, 110, 0.08); }
.type-option.active { border-color: rgba(15, 118, 110, 0.28); background: rgba(15, 118, 110, 0.12); color: var(--success-500); }
.type-option.deduct:hover { border-color: rgba(220, 38, 38, 0.24); color: var(--danger-500); background: rgba(220, 38, 38, 0.08); }
.type-option.deduct.active { border-color: rgba(220, 38, 38, 0.28); background: rgba(220, 38, 38, 0.12); color: var(--danger-500); }
</style>
