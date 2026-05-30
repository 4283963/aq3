<template>
  <div class="reservations-page min-h-screen bg-gradient-to-br from-gray-50 to-amber-50 py-8">
    <div class="max-w-4xl mx-auto px-6">
      <div class="page-header mb-8">
        <h1 class="text-3xl font-bold text-gray-800 mb-2">我的价格预约</h1>
        <p class="text-gray-500">设置心理价位，降价到目标时自动提醒您</p>
      </div>
      
      <div v-if="loading" class="loading-state py-20">
        <div class="spinner"></div>
        <p class="text-gray-500 mt-4">加载预约列表中...</p>
      </div>
      
      <div v-else-if="store.userReservations.length === 0" class="empty-state py-16 text-center">
        <div class="w-20 h-20 bg-amber-100 rounded-full flex items-center justify-center mx-auto mb-4">
          <Target class="w-10 h-10 text-amber-500" />
        </div>
        <h3 class="text-xl font-semibold text-gray-700 mb-2">暂无价格预约</h3>
        <p class="text-gray-500 mb-6">去商品详情页设置您的心理价位，等待捡漏时机</p>
        <RouterLink to="/" class="inline-flex items-center gap-2 px-6 py-3 bg-gradient-to-r from-amber-500 to-orange-500 text-white font-semibold rounded-xl hover:from-amber-600 hover:to-orange-600 transition-all">
          <ShoppingBag class="w-5 h-5" />
          去逛逛
        </RouterLink>
      </div>
      
      <div v-else class="space-y-4">
        <div class="filter-tabs flex gap-2 mb-6 p-1 bg-white rounded-xl shadow-sm">
          <button
            v-for="tab in tabs"
            :key="tab.value"
            @click="activeTab = tab.value"
            :class="[
              'flex-1 py-2.5 px-4 rounded-lg font-medium text-sm transition-all',
              activeTab === tab.value
                ? 'bg-gradient-to-r from-amber-500 to-orange-500 text-white shadow-md'
                : 'text-gray-600 hover:bg-gray-100'
            ]"
          >
            {{ tab.label }} ({{ getCount(tab.value) }})
          </button>
        </div>
        
        <TransitionGroup name="list" tag="div" class="space-y-4">
          <div
            v-for="reservation in filteredReservations"
            :key="reservation.id"
            class="reservation-card bg-white rounded-2xl shadow-sm overflow-hidden"
          >
            <div class="flex">
              <div class="w-32 h-32 flex-shrink-0">
                <img
                  v-if="reservation.item?.imageUrl"
                  :src="reservation.item.imageUrl"
                  :alt="reservation.item?.name"
                  class="w-full h-full object-cover"
                />
                <div v-else class="w-full h-full bg-gray-100 flex items-center justify-center">
                  <Package class="w-8 h-8 text-gray-400" />
                </div>
              </div>
              
              <div class="flex-1 p-4">
                <div class="flex items-start justify-between">
                  <div class="flex-1 min-w-0">
                    <h3 class="font-semibold text-gray-800 truncate">
                      {{ reservation.item?.name || `商品 #${reservation.itemId}` }}
                    </h3>
                    <div class="flex items-center gap-4 mt-2">
                      <div>
                        <span class="text-xs text-gray-500">目标价格</span>
                        <p class="text-xl font-bold text-orange-600">¥{{ reservation.targetPrice.toFixed(2) }}</p>
                      </div>
                      <div>
                        <span class="text-xs text-gray-500">当前价格</span>
                        <p class="text-lg font-semibold text-green-600">
                          ¥{{ reservation.item?.currentPrice?.toFixed(2) || '--' }}
                        </p>
                      </div>
                    </div>
                  </div>
                  <span :class="getStatusClass(reservation.status)" class="status-badge">
                    {{ getStatusText(reservation.status) }}
                  </span>
                </div>
                
                <div class="flex items-center justify-between mt-4">
                  <span class="text-xs text-gray-400">
                    创建于 {{ formatTime(reservation.createTime) }}
                  </span>
                  <div class="flex gap-2">
                    <button
                      v-if="reservation.status === 'ACTIVE'"
                      @click="goToItem(reservation.itemId)"
                      class="px-4 py-2 text-sm font-medium text-green-600 bg-green-50 rounded-lg hover:bg-green-100 transition-colors"
                    >
                      去购买
                    </button>
                    <button
                      v-if="reservation.status === 'ACTIVE'"
                      @click="cancelReservation(reservation.id)"
                      :disabled="cancellingId === reservation.id"
                      class="px-4 py-2 text-sm font-medium text-red-600 bg-red-50 rounded-lg hover:bg-red-100 transition-colors disabled:opacity-50"
                    >
                      <Loader2 v-if="cancellingId === reservation.id" class="w-4 h-4 animate-spin inline-block mr-1" />
                      取消
                    </button>
                  </div>
                </div>
              </div>
            </div>
            
            <div v-if="reservation.status === 'ACTIVE' && reservation.item" class="progress-section bg-gray-50 px-4 py-3">
              <div class="flex items-center justify-between text-xs text-gray-500 mb-2">
                <span>距离目标价还差 ¥{{ Math.max(0, reservation.item.currentPrice - reservation.targetPrice).toFixed(2) }}</span>
                <span>{{ getProgress(reservation) }}%</span>
              </div>
              <div class="h-2 bg-gray-200 rounded-full overflow-hidden">
                <div
                  class="h-full bg-gradient-to-r from-amber-400 to-orange-500 transition-all duration-500"
                  :style="{ width: getProgress(reservation) + '%' }"
                />
              </div>
            </div>
          </div>
        </TransitionGroup>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useAuctionStore } from '@/stores/auction'
import { Target, ShoppingBag, Package, Loader2 } from 'lucide-vue-next'
import type { ReservationStatus } from '@/types'

const router = useRouter()
const store = useAuctionStore()

const loading = ref(true)
const activeTab = ref<ReservationStatus | 'all'>('all')
const cancellingId = ref<number | null>(null)

const tabs = [
  { label: '全部', value: 'all' as const },
  { label: '等待降价', value: 'ACTIVE' as const },
  { label: '已通知', value: 'TRIGGERED' as const },
  { label: '已过期', value: 'EXPIRED' as const },
]

const filteredReservations = computed(() => {
  if (activeTab.value === 'all') {
    return store.userReservations
  }
  return store.userReservations.filter(r => r.status === activeTab.value)
})

const getCount = (status: ReservationStatus | 'all') => {
  if (status === 'all') return store.userReservations.length
  return store.userReservations.filter(r => r.status === status).length
}

const getStatusClass = (status: ReservationStatus) => {
  switch (status) {
    case 'ACTIVE': return 'bg-green-100 text-green-700'
    case 'TRIGGERED': return 'bg-orange-100 text-orange-700'
    case 'EXPIRED': return 'bg-gray-100 text-gray-600'
    case 'CANCELLED': return 'bg-red-100 text-red-600'
    default: return 'bg-gray-100 text-gray-600'
  }
}

const getStatusText = (status: ReservationStatus) => {
  switch (status) {
    case 'ACTIVE': return '等待降价'
    case 'TRIGGERED': return '已通知'
    case 'EXPIRED': return '已过期'
    case 'CANCELLED': return '已取消'
    default: return status
  }
}

const getProgress = (reservation: any) => {
  if (!reservation.item) return 0
  const { originalPrice, minPrice, currentPrice } = reservation.item
  const targetPrice = reservation.targetPrice
  
  if (currentPrice <= targetPrice) return 100
  
  const totalRange = originalPrice - minPrice
  const achieved = originalPrice - currentPrice
  const target = originalPrice - targetPrice
  
  return Math.min(100, Math.round((achieved / target) * 100))
}

const formatTime = (time: string) => {
  const date = new Date(time)
  return date.toLocaleDateString('zh-CN', { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' })
}

const cancelReservation = async (id: number) => {
  cancellingId.value = id
  try {
    await store.cancelReservation(id)
  } finally {
    cancellingId.value = null
  }
}

const goToItem = (itemId: number) => {
  router.push(`/item/${itemId}`)
}

onMounted(async () => {
  await store.fetchUserReservations()
  loading.value = false
})
</script>

<style scoped>
.reservation-card {
  transition: all 0.3s;
}

.reservation-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.08);
}

.status-badge {
  padding: 4px 12px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 600;
  flex-shrink: 0;
}

.spinner {
  width: 48px;
  height: 48px;
  border: 4px solid #e5e7eb;
  border-top-color: #f59e0b;
  border-radius: 50%;
  animation: spin 1s linear infinite;
  margin: 0 auto;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.list-enter-active,
.list-leave-active {
  transition: all 0.3s ease;
}

.list-enter-from {
  opacity: 0;
  transform: translateY(-20px);
}

.list-leave-to {
  opacity: 0;
  transform: translateX(20px);
}

.list-move {
  transition: transform 0.3s ease;
}
</style>
