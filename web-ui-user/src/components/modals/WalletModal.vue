<script setup lang="ts">
import { ref, onMounted, computed, watch } from 'vue';
import { TrendingUp, TrendingDown, Wallet, History, Coins } from 'lucide-vue-next';
import { getWalletBalance, getTransactions } from '@/api/user/wallet';
import { useToast } from '@/composables/useToast';
import { resolveErrorMessage } from '@/utils/api-helper';
import BaseModal from './BaseModal.vue';

const props = defineProps<{
  visible: boolean;
}>();

const emit = defineEmits<{
  (e: 'update:visible', value: boolean): void;
}>();

const toast = useToast();
const loading = ref(false);
const activeTab = ref<'balance' | 'transactions'>('balance');

// 钱包余额数据
interface WalletBalance {
  currencyCode: string;
  currencyName: string;
  currencyIcon: string;
  currencyColor: string;
  balance: number;
  frozenAmount: number;
  totalIncome: number;
  totalExpense: number;
}

const wallets = ref<WalletBalance[]>([]);

// 交易记录数据
interface Transaction {
  id: number;
  currencyName: string;
  currencyIcon: string;
  currencyColor: string;
  transactionType: 'INCOME' | 'EXPENSE';
  amount: number;
  balanceBefore: number;
  balanceAfter: number;
  source: string;
  remark: string;
  createTime: string;
}

const transactions = ref<Transaction[]>([]);
const transactionPage = ref(1);
const transactionSize = ref(20);
const transactionTotal = ref(0);
const hasMoreTransactions = computed(() => transactions.value.length < transactionTotal.value);

// 加载钱包余额
const loadWalletBalance = async () => {
  try {
    loading.value = true;
    const res = await getWalletBalance();
    if (res.code === 200) {
      wallets.value = res.data || [];
    }
  } catch (error: unknown) {
    toast.error(resolveErrorMessage(error, '加载钱包余额失败'));
  } finally {
    loading.value = false;
  }
};

// 加载交易记录
const loadTransactions = async (loadMore = false) => {
  try {
    loading.value = true;
    const res = await getTransactions({
      page: transactionPage.value,
      size: transactionSize.value
    });
    if (res.code === 200) {
      const newTransactions = res.data.records || [];
      if (loadMore) {
        transactions.value = [...transactions.value, ...newTransactions];
      } else {
        transactions.value = newTransactions;
      }
      transactionTotal.value = res.data.total || 0;
    }
  } catch (error: unknown) {
    toast.error(resolveErrorMessage(error, '加载交易记录失败'));
  } finally {
    loading.value = false;
  }
};

// 加载更多交易记录
const loadMoreTransactions = () => {
  if (!loading.value && hasMoreTransactions.value) {
    transactionPage.value++;
    loadTransactions(true);
  }
};

// 切换标签页
const switchTab = (tab: 'balance' | 'transactions') => {
  activeTab.value = tab;
  if (tab === 'transactions' && transactions.value.length === 0) {
    loadTransactions();
  }
};

// 格式化交易来源
const formatSource = (source: string) => {
  const sourceMap: Record<string, string> = {
    'CHECK_IN': '签到奖励',
    'ARTICLE_PUBLISH': '发布文章',
    'COMMENT': '评论奖励',
    'LIKE': '点赞奖励',
    'SYSTEM_GIFT': '系统赠送',
    'ADMIN_GIFT': '管理员赠送',
    'PURCHASE': '购买消费',
    'TRANSFER_OUT': '转账支出',
    'TRANSFER_IN': '转账收入'
  };
  return sourceMap[source] || source;
};

// 格式化时间
const formatTime = (time: string) => {
  const date = new Date(time);
  const now = new Date();
  const diff = now.getTime() - date.getTime();
  const days = Math.floor(diff / (1000 * 60 * 60 * 24));
  
  if (days === 0) {
    const hours = Math.floor(diff / (1000 * 60 * 60));
    if (hours === 0) {
      const minutes = Math.floor(diff / (1000 * 60));
      return minutes === 0 ? '刚刚' : `${minutes}分钟前`;
    }
    return `${hours}小时前`;
  } else if (days === 1) {
    return '昨天';
  } else if (days < 7) {
    return `${days}天前`;
  } else {
    return date.toLocaleDateString('zh-CN', { month: '2-digit', day: '2-digit' });
  }
};

// 关闭模态框
const handleClose = () => {
  emit('update:visible', false);
};

// 初始化
onMounted(() => {
  if (props.visible) {
    loadWalletBalance();
  }
});

// 监听visible变化，当打开时加载数据
watch(() => props.visible, (newVal) => {
  if (newVal) {
    loadWalletBalance();
    transactionPage.value = 1;
    transactions.value = [];
  }
});
</script>

<template>
  <BaseModal
    :show="visible"
    @close="handleClose"
    title="我的钱包"
    size="large"
  >
    <div class="wallet-modal">
      <!-- 标签页切换 -->
      <div class="tabs">
        <button
          :class="['tab-btn', { active: activeTab === 'balance' }]"
          @click="switchTab('balance')"
        >
          <Wallet class="w-4 h-4" />
          <span>余额</span>
        </button>
        <button
          :class="['tab-btn', { active: activeTab === 'transactions' }]"
          @click="switchTab('transactions')"
        >
          <History class="w-4 h-4" />
          <span>交易记录</span>
        </button>
      </div>

      <!-- 余额页面 -->
      <div v-if="activeTab === 'balance'" class="balance-content">
        <div v-if="loading" class="loading-state">
          <div class="animate-spin rounded-full h-8 w-8 border-b-2 border-indigo-600"></div>
          <p class="text-gray-500 dark:text-slate-400 mt-2">加载中...</p>
        </div>
        
        <div v-else-if="wallets.length === 0" class="empty-state">
          <Coins class="w-16 h-16 text-gray-300 dark:text-slate-600 mb-4" />
          <p class="text-gray-500 dark:text-slate-400">暂无钱包数据</p>
        </div>

        <div v-else class="wallet-grid">
          <div
            v-for="wallet in wallets"
            :key="wallet.currencyCode"
            class="wallet-card"
          >
            <div class="wallet-header">
              <div class="currency-icon">
                <img v-if="wallet.currencyIcon && (wallet.currencyIcon.startsWith('http') || wallet.currencyIcon.startsWith('/'))" :src="wallet.currencyIcon" class="currency-icon-img" />
                <span v-else>{{ wallet.currencyIcon || '🪙' }}</span>
              </div>
              <div class="currency-info">
                <h3 class="currency-name">{{ wallet.currencyName }}</h3>
                <p class="currency-code">{{ wallet.currencyCode }}</p>
              </div>
            </div>
            
            <div class="wallet-balance">
              <div class="balance-label">可用余额</div>
              <div class="balance-amount">{{ wallet.balance.toFixed(2) }}</div>
            </div>

            <div class="wallet-stats">
              <div class="stat-item">
                <TrendingUp class="stat-icon text-green-500" />
                <div class="stat-info">
                  <div class="stat-label">累计收入</div>
                  <div class="stat-value text-green-600 dark:text-green-400">
                    +{{ wallet.totalIncome.toFixed(2) }}
                  </div>
                </div>
              </div>
              <div class="stat-item">
                <TrendingDown class="stat-icon text-red-500" />
                <div class="stat-info">
                  <div class="stat-label">累计支出</div>
                  <div class="stat-value text-red-600 dark:text-red-400">
                    -{{ wallet.totalExpense.toFixed(2) }}
                  </div>
                </div>
              </div>
            </div>

            <div v-if="wallet.frozenAmount > 0" class="frozen-amount">
              <span class="frozen-label">冻结：</span>
              <span class="frozen-value">{{ wallet.frozenAmount.toFixed(2) }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 交易记录页面 -->
      <div v-if="activeTab === 'transactions'" class="transactions-content">
        <div v-if="loading && transactions.length === 0" class="loading-state">
          <div class="animate-spin rounded-full h-8 w-8 border-b-2 border-indigo-600"></div>
          <p class="text-gray-500 dark:text-slate-400 mt-2">加载中...</p>
        </div>

        <div v-else-if="transactions.length === 0" class="empty-state">
          <History class="w-16 h-16 text-gray-300 dark:text-slate-600 mb-4" />
          <p class="text-gray-500 dark:text-slate-400">暂无交易记录</p>
        </div>

        <div v-else class="transaction-list">
          <div
            v-for="tx in transactions"
            :key="tx.id"
            class="transaction-item"
          >
            <div class="tx-icon">
              <img v-if="tx.currencyIcon && (tx.currencyIcon.startsWith('http') || tx.currencyIcon.startsWith('/'))" :src="tx.currencyIcon" class="tx-icon-img" />
              <span v-else>{{ tx.currencyIcon || '🪙' }}</span>
            </div>
            <div class="tx-info">
              <div class="tx-title">{{ tx.remark || formatSource(tx.source) }}</div>
              <div class="tx-time">{{ formatTime(tx.createTime) }}</div>
            </div>
            <div :class="['tx-amount', tx.transactionType.toLowerCase()]">
              {{ tx.transactionType === 'INCOME' ? '+' : '-' }}{{ tx.amount.toFixed(2) }}
            </div>
          </div>

          <!-- 加载更多按钮 -->
          <div v-if="hasMoreTransactions" class="load-more">
            <button
              @click="loadMoreTransactions"
              :disabled="loading"
              class="load-more-btn"
            >
              {{ loading ? '加载中...' : '加载更多' }}
            </button>
          </div>
        </div>
      </div>
    </div>
  </BaseModal>
</template>

<style scoped>
.wallet-modal {
  @apply min-h-[400px] p-4;
}

.tabs {
  @apply flex gap-2 mb-4 border-b border-gray-200 dark:border-slate-700;
}

.tab-btn {
  @apply flex items-center gap-2 px-4 py-2 text-sm font-medium text-gray-600 dark:text-slate-400 
         border-b-2 border-transparent transition-all hover:text-indigo-600 dark:hover:text-indigo-400;
}

.tab-btn.active {
  @apply text-indigo-600 dark:text-indigo-400 border-indigo-600 dark:border-indigo-400;
}

.loading-state,
.empty-state {
  @apply flex flex-col items-center justify-center py-12;
}

/* 余额页面样式 */
.wallet-grid {
  @apply grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-3;
}

.wallet-card {
  @apply bg-gradient-to-br from-white to-gray-50 dark:from-slate-800 dark:to-slate-900 
         rounded-lg p-3 border border-gray-200 dark:border-slate-700 
         hover:shadow-md transition-all;
}

.wallet-header {
  @apply flex items-center gap-2 mb-2;
}

.currency-icon {
  @apply text-xl flex items-center justify-center;
}

.currency-icon-img {
  @apply w-6 h-6 rounded object-contain;
}

.currency-info {
  @apply flex-1;
}

.currency-name {
  @apply text-sm font-bold text-gray-900 dark:text-white;
}

.currency-code {
  @apply text-xs text-gray-500 dark:text-slate-400;
}

.wallet-balance {
  @apply mb-2 pb-2 border-b border-gray-200 dark:border-slate-700;
}

.balance-label {
  @apply text-xs text-gray-500 dark:text-slate-400 mb-0.5;
}

.balance-amount {
  @apply text-xl font-bold text-indigo-600 dark:text-indigo-400;
}

.wallet-stats {
  @apply space-y-1;
}

.stat-item {
  @apply flex items-center gap-1.5;
}

.stat-icon {
  @apply w-3 h-3 flex-shrink-0;
}

.stat-info {
  @apply flex-1 flex items-center justify-between;
}

.stat-label {
  @apply text-xs text-gray-600 dark:text-slate-400;
}

.stat-value {
  @apply text-xs font-semibold;
}

.frozen-amount {
  @apply mt-2 pt-2 border-t border-gray-200 dark:border-slate-700 text-xs;
}

.frozen-label {
  @apply text-gray-600 dark:text-slate-400;
}

.frozen-value {
  @apply font-semibold text-orange-600 dark:text-orange-400;
}

/* 交易记录页面样式 */
.transactions-content {
  @apply max-h-[500px] overflow-y-auto p-4;
}

.transaction-list {
  @apply space-y-2;
}

.transaction-item {
  @apply flex items-center gap-2 p-3 bg-gray-50 dark:bg-slate-800/50 rounded-lg 
         hover:bg-gray-100 dark:hover:bg-slate-700/50 transition-colors;
}

.tx-icon {
  @apply text-xl flex items-center justify-center;
}

.tx-icon-img {
  @apply w-6 h-6 rounded object-contain;
}

.tx-info {
  @apply flex-1 min-w-0;
}

.tx-title {
  @apply text-sm font-medium text-gray-900 dark:text-white truncate;
}

.tx-time {
  @apply text-xs text-gray-500 dark:text-slate-400 mt-0.5;
}

.tx-amount {
  @apply text-base font-bold flex-shrink-0;
}

.tx-amount.income {
  @apply text-green-600 dark:text-green-400;
}

.tx-amount.expense {
  @apply text-red-600 dark:text-red-400;
}

.load-more {
  @apply flex justify-center mt-4;
}

.load-more-btn {
  @apply px-6 py-2 text-sm font-medium text-indigo-600 dark:text-indigo-400 
         hover:bg-indigo-50 dark:hover:bg-indigo-900/20 rounded-lg transition-colors
         disabled:opacity-50 disabled:cursor-not-allowed;
}
</style>
