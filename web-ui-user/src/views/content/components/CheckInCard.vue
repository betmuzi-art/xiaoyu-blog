<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue';
import { Calendar, CheckCircle, Flame, Gift, Trophy, ChevronUp, ChevronDown } from 'lucide-vue-next';
import { checkIn, getCheckInInfo, type CheckInVO, type WeekCheckInRecord } from '@/api/user/check-in';
import { extractApiData, resolveErrorMessage } from '@/utils/api-helper';
import { ElMessage } from 'element-plus';
import { useUserStore } from '@/stores/user';
import { useRouter, useRoute } from 'vue-router';

const emit = defineEmits<{
  checkIn: [];
}>();

const userStore = useUserStore();
const router = useRouter();
const route = useRoute();

// 签到信息
const checkInInfo = ref<CheckInVO | null>(null);
const isAnimating = ref(false);
const loading = ref(false);
const isCollapsed = ref(true); // 默认折叠状态

const weekDays = ['一', '二', '三', '四', '五', '六', '日'];
const isGuest = computed(() => !userStore.isLoggedIn);

// 今天是星期几
const todayIndex = computed(() => {
  const today = new Date().getDay();
  return today === 0 ? 6 : today - 1;
});

// 签到奖励等级
const rewardLevel = computed(() => {
  const days = checkInInfo.value?.consecutiveDays || 0;
  if (days >= 30) return { level: '黄金', color: 'from-yellow-400 to-orange-500', icon: Trophy };
  if (days >= 14) return { level: '白银', color: 'from-gray-300 to-gray-400', icon: Trophy };
  if (days >= 7) return { level: '青铜', color: 'from-orange-400 to-orange-600', icon: Trophy };
  return { level: '新手', color: 'from-blue-400 to-indigo-500', icon: Gift };
});

// 加载签到信息
const loadCheckInInfo = async () => {
  if (isGuest.value) {
    checkInInfo.value = null;
    return;
  }

  try {
    const res = await getCheckInInfo();
    checkInInfo.value = extractApiData(res);
  } catch (error) {
    console.error('加载签到信息失败:', error);
  }
};

// 处理签到
const handleCheckIn = async () => {
  if (isGuest.value) {
    router.push({
      path: '/login',
      query: { redirect: route.fullPath }
    });
    return;
  }

  if (checkInInfo.value?.hasCheckedInToday || loading.value) return;
  
  loading.value = true;
  isAnimating.value = true;
  
  try {
    const res = await checkIn();
    checkInInfo.value = extractApiData(res);
    
    ElMessage.success({
      message: `签到成功！获得 ${checkInInfo.value?.todayRewardPoints || 5} 积分`,
      duration: 2000
    });
    
    emit('checkIn');
  } catch (error: unknown) {
    const errorMsg = resolveErrorMessage(error, '签到失败');
    ElMessage.error(errorMsg);
  } finally {
    loading.value = false;
    setTimeout(() => {
      isAnimating.value = false;
    }, 1000);
  }
};

onMounted(() => {
  loadCheckInInfo();
});

watch(
  () => userStore.isLoggedIn,
  (loggedIn) => {
    if (loggedIn) {
      loadCheckInInfo();
      return;
    }

    checkInInfo.value = null;
    loading.value = false;
    isAnimating.value = false;
  }
);
</script>

<template>
  <div class="bg-white dark:bg-slate-800/60 dark:backdrop-blur-md rounded-xl shadow-md border border-gray-100 dark:border-slate-700/50 overflow-hidden">
    <!-- 标题 -->
    <div class="flex items-center justify-between p-5 pb-4">
      <div class="flex items-center gap-2">
        <div class="p-2 bg-gradient-to-br from-orange-100 to-red-100 dark:from-orange-900/40 dark:to-red-900/40 rounded-lg">
          <Calendar class="w-5 h-5 text-orange-600 dark:text-orange-400" />
        </div>
        <h3 class="text-lg font-bold text-gray-900 dark:text-white">每日签到</h3>
      </div>
      
      <div class="flex items-center gap-2">
        <!-- 连续签到天数 -->
        <div class="flex items-center gap-1 px-2 py-1 bg-gradient-to-r from-orange-50 to-red-50 dark:from-orange-900/20 dark:to-red-900/20 rounded-lg border border-orange-200 dark:border-orange-800/50">
          <Flame class="w-4 h-4 text-orange-500 dark:text-orange-400" />
          <span class="text-sm font-bold text-orange-600 dark:text-orange-400">{{ checkInInfo?.consecutiveDays || 0 }}</span>
        </div>
        
        <!-- 折叠按钮 -->
        <button
          @click="isCollapsed = !isCollapsed"
          class="p-1.5 rounded-lg hover:bg-gray-100 dark:hover:bg-slate-700/60 transition-colors text-gray-600 dark:text-slate-400"
          :title="isCollapsed ? '展开' : '收起'"
        >
          <ChevronUp v-if="!isCollapsed" class="w-5 h-5" />
          <ChevronDown v-else class="w-5 h-5" />
        </button>
      </div>
    </div>

    <!-- 可折叠内容 -->
    <Transition name="collapse">
      <div v-show="!isCollapsed" class="px-5 pb-5">
        <!-- 签到按钮 -->
        <button
          @click="handleCheckIn"
          :disabled="(!isGuest && checkInInfo?.hasCheckedInToday) || loading"
          :class="[
            'w-full py-3 rounded-lg font-bold text-base transition-all mb-4 relative overflow-hidden',
            isGuest
              ? 'bg-gradient-to-r from-sky-500 to-indigo-500 hover:from-sky-600 hover:to-indigo-600 text-white shadow-lg hover:shadow-xl hover:scale-[1.02]'
              : checkInInfo?.hasCheckedInToday
              ? 'bg-gray-100 dark:bg-slate-700/60 text-gray-400 dark:text-slate-500 cursor-not-allowed'
              : 'bg-gradient-to-r from-orange-500 to-red-500 hover:from-orange-600 hover:to-red-600 text-white shadow-lg hover:shadow-xl hover:scale-[1.02]'
          ]"
        >
          <!-- 签到动画 -->
          <div
            v-if="isAnimating"
            class="absolute inset-0 bg-gradient-to-r from-yellow-400 via-orange-400 to-red-400 animate-pulse"
          ></div>
          
          <span class="relative z-10 flex items-center justify-center gap-2">
            <CheckCircle v-if="!isGuest && checkInInfo?.hasCheckedInToday" class="w-5 h-5" />
            <Gift v-else class="w-5 h-5" />
            {{ isGuest ? '登录后签到' : (checkInInfo?.hasCheckedInToday ? '今日已签到' : '立即签到') }}
          </span>
        </button>

        <p v-if="isGuest" class="text-xs text-gray-500 dark:text-slate-400 mb-4 text-center">
          登录后可查看签到记录、连续天数和奖励进度
        </p>

        <!-- 本周签到记录 -->
        <div class="mb-4">
          <p class="text-xs text-gray-500 dark:text-slate-400 mb-2">本周签到</p>
          <div class="grid grid-cols-7 gap-2">
            <div
              v-for="(record, index) in checkInInfo?.weekRecords || []"
              :key="index"
              class="text-center"
            >
              <div class="text-xs text-gray-500 dark:text-slate-400 mb-1">{{ weekDays[index] }}</div>
              <div
                :class="[
                  'w-full aspect-square rounded-lg flex items-center justify-center transition-all',
                  record.checked
                    ? record.isToday
                      ? 'bg-gradient-to-br from-orange-500 to-red-500 text-white shadow-lg scale-110'
                      : 'bg-gradient-to-br from-orange-100 to-red-100 dark:from-orange-900/40 dark:to-red-900/40 text-orange-600 dark:text-orange-400'
                    : 'bg-gray-100 dark:bg-slate-700/60 text-gray-300 dark:text-slate-600'
                ]"
              >
                <CheckCircle v-if="record.checked" class="w-4 h-4" />
                <div v-else class="w-2 h-2 rounded-full bg-current"></div>
              </div>
            </div>
          </div>
        </div>

        <!-- 统计信息 -->
        <div class="grid grid-cols-2 gap-3 mb-4">
          <div class="bg-gradient-to-br from-blue-50 to-indigo-50 dark:from-blue-900/20 dark:to-indigo-900/20 rounded-lg p-3 border border-blue-100 dark:border-blue-800/30">
            <p class="text-xs text-gray-600 dark:text-slate-400 mb-1">累计签到</p>
            <p class="text-xl font-bold text-blue-600 dark:text-blue-400">{{ checkInInfo?.totalDays || 0 }}</p>
          </div>
          <div class="bg-gradient-to-br from-purple-50 to-pink-50 dark:from-purple-900/20 dark:to-pink-900/20 rounded-lg p-3 border border-purple-100 dark:border-purple-800/30">
            <p class="text-xs text-gray-600 dark:text-slate-400 mb-1">连续签到</p>
            <p class="text-xl font-bold text-purple-600 dark:text-purple-400">{{ checkInInfo?.consecutiveDays || 0 }}</p>
          </div>
        </div>

        <!-- 等级徽章 -->
        <div :class="[
          'flex items-center justify-between p-3 rounded-lg bg-gradient-to-r',
          rewardLevel.color
        ]">
          <div class="flex items-center gap-2">
            <component :is="rewardLevel.icon" class="w-5 h-5 text-white" />
            <div>
              <p class="text-xs text-white/80">当前等级</p>
              <p class="text-sm font-bold text-white">{{ checkInInfo?.currentLevel || '新手' }}</p>
            </div>
          </div>
          <div class="text-right">
            <p class="text-xs text-white/80">下一等级</p>
            <p class="text-xs font-semibold text-white">
              {{ checkInInfo?.daysToNextLevel ? `还需${checkInInfo.daysToNextLevel}天` : '已满级' }}
            </p>
          </div>
        </div>
      </div>
    </Transition>
  </div>
</template>

<style scoped>
@keyframes pulse {
  0%, 100% {
    opacity: 1;
  }
  50% {
    opacity: 0.5;
  }
}

.animate-pulse {
  animation: pulse 0.5s ease-in-out;
}

/* 折叠动画 */
.collapse-enter-active,
.collapse-leave-active {
  transition: all 0.3s ease;
  max-height: 1000px;
  overflow: hidden;
}

.collapse-enter-from,
.collapse-leave-to {
  max-height: 0;
  opacity: 0;
  transform: translateY(-10px);
}

.collapse-enter-to,
.collapse-leave-from {
  max-height: 1000px;
  opacity: 1;
  transform: translateY(0);
}
</style>
