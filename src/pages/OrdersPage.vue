<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useAuctionStore } from '@/stores/auction'
import { ArrowLeft, Clock, MapPin, Package, CheckCircle, XCircle, Hourglass } from 'lucide-vue-next'
import { useRouter } from 'vue-router'
import type { AuctionOrder } from '@/types'

const router = useRouter()
const store = useAuctionStore()

const loading = ref(true)
const activeTab = ref<'all' | 'locked' | 'completed'>('all')

const filteredOrders = computed(() => {
  if (activeTab.value === 'all') return store.userOrders
  if (activeTab.value === 'locked') {
    return store.userOrders.filter(o => o.status === 'LOCKED')
  }
  return store.userOrders.filter(o => ['PICKED_UP', 'EXPIRED', 'CANCELLED'].includes(o.status))
})

const loadData = async () => {
  loading.value = true
  await store.fetchUserOrders()
  loading.value = false
}

const goBack = () => {
  router.push('/')
}

const getStatusInfo = (status: AuctionOrder['status']) => {
  switch (status) {
    case 'LOCKED':
      return { text: '待取货', color: 'text-orange-500', bg: 'bg-orange-50', icon: Hourglass }
    case 'PICKED_UP':
      return { text: '已取货', color: 'text-green-500', bg: 'bg-green-50', icon: CheckCircle }
    case 'EXPIRED':
      return { text: '已过期', color: 'text-red-500', bg: 'bg-red-50', icon: XCircle }
    case 'CANCELLED':
      return { text: '已取消', color: 'text-gray-500', bg: 'bg-gray-50', icon: XCircle }
    default:
      return { text: status, color: 'text-gray-500', bg: 'bg-gray-50', icon: Package }
  }
}

onMounted(() => {
  loadData()
})
</script>

<template>
  <div class="orders-page min-h-screen bg-gradient-to-br from-gray-50 to-green-50">
    <div class="max-w-4xl mx-auto px-6 py-8">
      <button class="back-btn flex items-center gap-2 text-gray-600 hover:text-gray-800 mb-8 transition-colors" @click="goBack">
        <ArrowLeft class="w-5 h-5" />
        <span>返回拍卖大厅</span>
      </button>
      
      <div class="page-header mb-8">
        <h1 class="text-3xl font-bold text-gray-800">我的订单</h1>
        <p class="text-gray-500 mt-2">查看您的锁单记录和取货状态</p>
      </div>
      
      <div class="tabs flex gap-2 mb-6">
        <button 
          class="tab-btn"
          :class="{ active: activeTab === 'all' }"
          @click="activeTab = 'all'"
        >
          全部
        </button>
        <button 
          class="tab-btn"
          :class="{ active: activeTab === 'locked' }"
          @click="activeTab = 'locked'"
        >
          待取货
        </button>
        <button 
          class="tab-btn"
          :class="{ active: activeTab === 'completed' }"
          @click="activeTab = 'completed'"
        >
          已完成
        </button>
      </div>
      
      <div v-if="loading" class="loading-state py-20">
        <div class="spinner"></div>
        <p class="text-gray-500 mt-4">加载订单中...</p>
      </div>
      
      <div v-else-if="filteredOrders.length === 0" class="empty-state py-20 text-center">
        <Package class="w-16 h-16 text-gray-300 mx-auto mb-4" />
        <p class="text-gray-500">暂无订单记录</p>
        <button 
          class="mt-4 px-6 py-2 bg-green-500 text-white rounded-xl font-medium hover:bg-green-600 transition-colors"
          @click="goBack"
        >
          去抢购
        </button>
      </div>
      
      <div v-else class="orders-list space-y-4">
        <div 
          v-for="order in filteredOrders" 
          :key="order.id"
          class="order-card"
        >
          <div class="order-header">
            <div class="order-id">
              <span class="label">订单号</span>
              <span class="value">#{{ order.id.toString().padStart(6, '0') }}</span>
            </div>
            <div class="order-status" :class="getStatusInfo(order.status).bg">
              <component :is="getStatusInfo(order.status).icon" class="w-4 h-4" :class="getStatusInfo(order.status).color" />
              <span :class="getStatusInfo(order.status).color">{{ getStatusInfo(order.status).text }}</span>
            </div>
          </div>
          
          <div class="order-info">
            <div class="info-item">
              <MapPin class="w-5 h-5 text-gray-400" />
              <div>
                <span class="label">取货柜号</span>
                <span class="value font-mono">{{ order.lockerNumber }}</span>
              </div>
            </div>
            
            <div class="info-item">
              <Clock class="w-5 h-5 text-gray-400" />
              <div>
                <span class="label">取货码</span>
                <span class="value font-mono tracking-wider">{{ order.pickupCode }}</span>
              </div>
            </div>
          </div>
          
          <div class="order-footer">
            <div class="order-time">
              <span class="text-gray-400 text-sm">锁定时间: {{ order.lockTime }}</span>
            </div>
            <div class="order-price">
              <span class="text-gray-500">成交价格</span>
              <span class="price">¥{{ order.price.toFixed(2) }}</span>
            </div>
          </div>
          
          <div v-if="order.status === 'LOCKED'" class="pickup-hint">
            <div class="hint-content">
              <Clock class="w-5 h-5 text-orange-500" />
              <div>
                <p class="font-medium text-orange-600">请尽快取货</p>
                <p class="text-sm text-orange-500">有效期至: {{ order.pickupExpireTime }}</p>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.back-btn {
  font-weight: 500;
}

.page-header h1 {
  font-size: 32px;
  font-weight: 800;
}

.tabs {
  background: white;
  padding: 6px;
  border-radius: 14px;
  display: inline-flex;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
}

.tab-btn {
  padding: 10px 20px;
  border: none;
  background: transparent;
  border-radius: 10px;
  font-weight: 600;
  color: #6b7280;
  cursor: pointer;
  transition: all 0.2s;
}

.tab-btn:hover {
  color: #374151;
}

.tab-btn.active {
  background: #22c55e;
  color: white;
  box-shadow: 0 2px 8px rgba(34, 197, 94, 0.3);
}

.order-card {
  background: white;
  border-radius: 20px;
  padding: 24px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.06);
  transition: all 0.3s;
}

.order-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
}

.order-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 16px;
  border-bottom: 1px solid #f3f4f6;
}

.order-id .label {
  font-size: 12px;
  color: #9ca3af;
  margin-right: 8px;
}

.order-id .value {
  font-size: 18px;
  font-weight: 700;
  color: #1f2937;
  font-family: 'SF Mono', monospace;
}

.order-status {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border-radius: 20px;
  font-size: 13px;
  font-weight: 600;
}

.order-info {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  margin-bottom: 20px;
}

.info-item {
  display: flex;
  align-items: center;
  gap: 12px;
}

.info-item .label {
  display: block;
  font-size: 12px;
  color: #9ca3af;
  margin-bottom: 2px;
}

.info-item .value {
  display: block;
  font-size: 16px;
  font-weight: 600;
  color: #1f2937;
}

.order-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.order-price {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.order-price .price {
  font-size: 24px;
  font-weight: 800;
  color: #22c55e;
  font-family: 'SF Mono', monospace;
}

.pickup-hint {
  margin-top: 16px;
  padding: 16px;
  background: linear-gradient(135deg, #fff7ed, #ffedd5);
  border-radius: 14px;
  border: 1px solid #fed7aa;
}

.hint-content {
  display: flex;
  align-items: center;
  gap: 12px;
}

.loading-state {
  text-align: center;
}

.spinner {
  width: 40px;
  height: 40px;
  border: 3px solid #e5e7eb;
  border-top-color: #22c55e;
  border-radius: 50%;
  animation: spin 1s linear infinite;
  margin: 0 auto;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
</style>
