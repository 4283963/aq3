<script setup lang="ts">
import { ref, onMounted, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuctionStore } from '@/stores/auction'
import { useWebSocket } from '@/composables/useWebSocket'
import PriceChart from '@/components/PriceChart.vue'
import LockSuccessModal from '@/components/LockSuccessModal.vue'
import PriceReservationForm from '@/components/PriceReservationForm.vue'
import { ArrowLeft, Clock, Package, AlertTriangle, Zap, Shield, CheckCircle2, Tag } from 'lucide-vue-next'
import type { LockResponse, PriceUpdateMessage, PriceReservation } from '@/types'
import { reservationApi } from '@/api'

const route = useRoute()
const router = useRouter()
const store = useAuctionStore()
const { connect, subscribeToItemPrice, connected } = useWebSocket()

const itemId = computed(() => Number(route.params.id))
const loading = ref(true)
const locking = ref(false)
const showLockModal = ref(false)
const lockResult = ref<LockResponse | null>(null)
const existingReservation = ref<PriceReservation | null>(null)
const reservationMessage = ref('')

const item = computed(() => store.selectedItem)
const priceHistory = computed(() => store.priceHistory)

const discount = computed(() => {
  if (!item.value) return 0
  return ((item.value.originalPrice - item.value.currentPrice) / item.value.originalPrice * 100).toFixed(1)
})

const timeRemaining = computed(() => {
  if (!item.value) return ''
  const expire = new Date(item.value.expireTime).getTime()
  const now = Date.now()
  const diff = expire - now
  
  if (diff <= 0) return '已过期'
  
  const hours = Math.floor(diff / (1000 * 60 * 60))
  const minutes = Math.floor((diff % (1000 * 60 * 60)) / (1000 * 60))
  const seconds = Math.floor((diff % (1000 * 60)) / 1000)
  
  if (hours > 0) {
    return `${hours}小时${minutes}分${seconds}秒`
  }
  return `${minutes}分${seconds}秒`
})

const isUrgent = computed(() => {
  if (!item.value) return false
  const expire = new Date(item.value.expireTime).getTime()
  return (expire - Date.now()) < 1000 * 60 * 60 * 2
})

const canLock = computed(() => {
  return item.value?.status === 'ACTIVE' && item.value?.stock > 0
})

const handlePriceUpdate = (message: PriceUpdateMessage) => {
  store.updateItemPrice(message)
  store.fetchPriceHistory(itemId.value)
}

const handleLock = async () => {
  if (!canLock.value || locking.value) return
  
  locking.value = true
  try {
    const result = await store.lockItem(itemId.value)
    lockResult.value = result
    if (result.success) {
      showLockModal.value = true
    }
  } catch (e) {
    console.error('锁单失败', e)
  } finally {
    locking.value = false
  }
}

const goBack = () => {
  router.back()
}

const closeLockModal = () => {
  showLockModal.value = false
  if (lockResult.value?.success) {
    router.push('/orders')
  }
}

const loadReservation = async () => {
  try {
    const response = await reservationApi.getUserReservationForItem(itemId.value, store.userId)
    if (response.data.success) {
      existingReservation.value = response.data.data
    }
  } catch (e) {
    console.error('获取预约信息失败', e)
  }
}

const loadData = async () => {
  loading.value = true
  await Promise.all([
    store.fetchItemDetail(itemId.value),
    store.fetchPriceHistory(itemId.value),
    loadReservation(),
  ])
  loading.value = false
}

const handleReservationSuccess = (reservation: PriceReservation) => {
  existingReservation.value = reservation
  reservationMessage.value = '预约成功！价格降到目标价时会通知您'
  setTimeout(() => {
    reservationMessage.value = ''
  }, 3000)
}

const handleReservationError = (message: string) => {
  reservationMessage.value = message
  setTimeout(() => {
    reservationMessage.value = ''
  }, 3000)
}

onMounted(() => {
  loadData()
  connect()
  
  setTimeout(() => {
    subscribeToItemPrice(itemId.value, handlePriceUpdate)
  }, 1000)
})

watch(() => route.params.id, () => {
  loadData()
  subscribeToItemPrice(itemId.value, handlePriceUpdate)
})
</script>

<template>
  <div class="detail-page min-h-screen bg-gradient-to-br from-gray-50 to-green-50">
    <div class="max-w-6xl mx-auto px-6 py-8">
      <button class="back-btn flex items-center gap-2 text-gray-600 hover:text-gray-800 mb-8 transition-colors" @click="goBack">
        <ArrowLeft class="w-5 h-5" />
        <span>返回拍卖大厅</span>
      </button>
      
      <div v-if="loading" class="loading-state py-20">
        <div class="spinner"></div>
        <p class="text-gray-500 mt-4">加载商品详情中...</p>
      </div>
      
      <div v-else-if="!item" class="empty-state py-20 text-center">
        <Package class="w-16 h-16 text-gray-300 mx-auto mb-4" />
        <p class="text-gray-500">商品不存在</p>
      </div>
      
      <div v-else class="detail-content">
        <div class="detail-grid">
          <div class="image-section">
            <div class="main-image">
              <img :src="item.imageUrl" :alt="item.name" class="w-full h-full object-cover" />
              
              <div class="image-badges">
                <div class="badge discount-badge">
                  -{{ discount }}%
                </div>
                <div v-if="isUrgent" class="badge urgent-badge">
                  <AlertTriangle class="w-3 h-3" />
                  即将过期
                </div>
              </div>
              
              <div class="stock-badge">
                库存 {{ item.stock }} 件
              </div>
            </div>
          </div>
          
          <div class="info-section">
            <div class="item-header">
              <h1 class="item-name">{{ item.name }}</h1>
              <p class="item-desc">{{ item.description }}</p>
            </div>
            
            <div class="price-section">
              <div class="price-row">
                <span class="current-price">¥{{ item.currentPrice.toFixed(2) }}</span>
                <span class="original-price">¥{{ item.originalPrice.toFixed(2) }}</span>
              </div>
              <div class="savings-text">
                立省 ¥{{ (item.originalPrice - item.currentPrice).toFixed(2) }}
              </div>
            </div>
            
            <div class="time-section" :class="{ urgent: isUrgent }">
              <Clock class="w-5 h-5" />
              <div class="time-info">
                <span class="time-label">距离过期</span>
                <span class="time-value">{{ timeRemaining }}</span>
              </div>
              <div class="connection-status" :class="{ connected: connected }">
                <span class="dot"></span>
                <span class="text">{{ connected ? '实时' : '离线' }}</span>
              </div>
            </div>
            
            <div class="chart-section">
              <PriceChart
                :price-history="priceHistory"
                :current-price="item.currentPrice"
                :original-price="item.originalPrice"
                :min-price="item.minPrice"
                height="280px"
              />
            </div>
            
            <div class="features">
              <div class="feature">
                <Shield class="w-5 h-5 text-green-500" />
                <span>正品保障</span>
              </div>
              <div class="feature">
                <CheckCircle2 class="w-5 h-5 text-green-500" />
                <span>冷链配送</span>
              </div>
              <div class="feature">
                <Zap class="w-5 h-5 text-green-500" />
                <span>即买即取</span>
              </div>
            </div>
            
            <div v-if="reservationMessage" class="reservation-message" :class="{ success: reservationMessage.includes('成功') }">
              {{ reservationMessage }}
            </div>
            
            <div v-if="canLock && item.status === 'ACTIVE'" class="reservation-section">
              <PriceReservationForm
                :item-id="itemId"
                :current-price="item.currentPrice"
                :min-price="item.minPrice"
                :existing-reservation="existingReservation"
                @success="handleReservationSuccess"
                @error="handleReservationError"
              />
            </div>
            
            <div class="lock-section">
              <button
                class="lock-btn"
                :class="{ 
                  'disabled': !canLock,
                  'loading': locking,
                  'urgent': isUrgent
                }"
                :disabled="!canLock || locking"
                @click="handleLock"
              >
                <Zap class="w-6 h-6" v-if="!locking" />
                <div class="spinner-sm" v-else></div>
                <span v-if="locking">锁定中...</span>
                <span v-else-if="!canLock">已售罄</span>
                <span v-else>一键锁单</span>
              </button>
              <p class="lock-hint">
                🔒 锁定后请在 <strong>3分钟</strong> 内前往自提柜扫码取货
              </p>
            </div>
          </div>
        </div>
      </div>
    </div>
    
    <LockSuccessModal
      :visible="showLockModal"
      :lock-result="lockResult"
      @close="closeLockModal"
    />
  </div>
</template>

<style scoped>
.back-btn {
  font-weight: 500;
}

.detail-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 48px;
}

.image-section {
  position: sticky;
  top: 100px;
  height: fit-content;
}

.main-image {
  position: relative;
  border-radius: 24px;
  overflow: hidden;
  aspect-ratio: 1;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.1);
}

.image-badges {
  position: absolute;
  top: 20px;
  left: 20px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.badge {
  padding: 8px 16px;
  border-radius: 12px;
  font-weight: 700;
  font-size: 14px;
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.discount-badge {
  background: linear-gradient(135deg, #ef4444, #f97316);
  color: white;
}

.urgent-badge {
  background: linear-gradient(135deg, #f59e0b, #d97706);
  color: white;
  animation: pulse 2s infinite;
}

@keyframes pulse {
  0%, 100% {
    opacity: 1;
  }
  50% {
    opacity: 0.8;
  }
}

.stock-badge {
  position: absolute;
  top: 20px;
  right: 20px;
  background: rgba(255, 255, 255, 0.95);
  color: #374151;
  padding: 8px 16px;
  border-radius: 12px;
  font-weight: 600;
  font-size: 14px;
  backdrop-filter: blur(10px);
}

.info-section {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.item-header {
  background: white;
  padding: 28px;
  border-radius: 20px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.06);
}

.item-name {
  font-size: 32px;
  font-weight: 800;
  color: #1f2937;
  margin-bottom: 12px;
  line-height: 1.2;
}

.item-desc {
  color: #6b7280;
  font-size: 16px;
  line-height: 1.6;
}

.price-section {
  background: linear-gradient(135deg, #f0fdf4, #ffffff);
  border: 2px solid #bbf7d0;
  padding: 28px;
  border-radius: 20px;
}

.price-row {
  display: flex;
  align-items: baseline;
  gap: 16px;
  margin-bottom: 8px;
}

.current-price {
  font-size: 56px;
  font-weight: 800;
  color: #22c55e;
  font-family: 'SF Mono', monospace;
  line-height: 1;
}

.original-price {
  font-size: 24px;
  color: #9ca3af;
  text-decoration: line-through;
}

.savings-text {
  color: #16a34a;
  font-weight: 600;
  font-size: 16px;
}

.time-section {
  display: flex;
  align-items: center;
  gap: 16px;
  background: white;
  padding: 20px 24px;
  border-radius: 16px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.04);
}

.time-section.urgent {
  background: linear-gradient(135deg, #fef2f2, #ffffff);
  border: 2px solid #fecaca;
}

.time-section.urgent .time-value {
  color: #ef4444;
}

.time-info {
  flex: 1;
}

.time-label {
  display: block;
  font-size: 13px;
  color: #9ca3af;
  margin-bottom: 4px;
}

.time-value {
  display: block;
  font-size: 20px;
  font-weight: 700;
  color: #1f2937;
  font-family: 'SF Mono', monospace;
}

.connection-status {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  background: #f3f4f6;
  border-radius: 20px;
  font-size: 12px;
  color: #9ca3af;
}

.connection-status.connected {
  background: #dcfce7;
  color: #16a34a;
}

.connection-status .dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #d1d5db;
}

.connection-status.connected .dot {
  background: #22c55e;
  animation: blink 1s infinite;
}

@keyframes blink {
  0%, 100% {
    opacity: 1;
  }
  50% {
    opacity: 0.5;
  }
}

.chart-section {
  background: white;
  padding: 20px;
  border-radius: 20px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.06);
}

.features {
  display: flex;
  gap: 24px;
  padding: 20px 0;
}

.feature {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #6b7280;
  font-size: 14px;
  font-weight: 500;
}

.lock-section {
  text-align: center;
}

.lock-btn {
  width: 100%;
  padding: 20px;
  background: linear-gradient(135deg, #22c55e, #16a34a);
  color: white;
  border: none;
  border-radius: 18px;
  font-size: 20px;
  font-weight: 800;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  transition: all 0.3s;
  box-shadow: 0 8px 24px rgba(34, 197, 94, 0.3);
}

.lock-btn:hover:not(.disabled):not(.loading) {
  transform: translateY(-2px);
  box-shadow: 0 12px 32px rgba(34, 197, 94, 0.4);
}

.lock-btn.urgent {
  background: linear-gradient(135deg, #f97316, #ea580c);
  box-shadow: 0 8px 24px rgba(249, 115, 22, 0.3);
  animation: urgent-glow 2s infinite;
}

@keyframes urgent-glow {
  0%, 100% {
    box-shadow: 0 8px 24px rgba(249, 115, 22, 0.3);
  }
  50% {
    box-shadow: 0 8px 32px rgba(249, 115, 22, 0.5);
  }
}

.lock-btn.disabled {
  background: #d1d5db;
  cursor: not-allowed;
  box-shadow: none;
}

.spinner-sm {
  width: 20px;
  height: 20px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-top-color: white;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.lock-hint {
  margin-top: 16px;
  color: #9ca3af;
  font-size: 14px;
}

.lock-hint strong {
  color: #f97316;
}

.loading-state {
  text-align: center;
}

.spinner {
  width: 48px;
  height: 48px;
  border: 4px solid #e5e7eb;
  border-top-color: #22c55e;
  border-radius: 50%;
  animation: spin 1s linear infinite;
  margin: 0 auto;
}

.reservation-section {
  margin-bottom: 8px;
}

.reservation-message {
  padding: 12px 16px;
  border-radius: 12px;
  font-size: 14px;
  font-weight: 500;
  margin-bottom: 16px;
  background: #fef2f2;
  color: #dc2626;
  border: 1px solid #fecaca;
}

.reservation-message.success {
  background: #f0fdf4;
  color: #16a34a;
  border: 1px solid #bbf7d0;
}
</style>
