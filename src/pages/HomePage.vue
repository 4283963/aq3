<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { useAuctionStore } from '@/stores/auction'
import { useWebSocket } from '@/composables/useWebSocket'
import AuctionItemCard from '@/components/AuctionItemCard.vue'
import { ShoppingBag, Zap, RefreshCw } from 'lucide-vue-next'
import type { PriceHistory } from '@/types'
import { auctionApi } from '@/api'

const store = useAuctionStore()
const { connected, connect, priceUpdates } = useWebSocket()

const priceHistoryMap = ref<Map<number, PriceHistory[]>>(new Map())
const loading = ref(true)
const updatingItems = ref<Set<number>>(new Set())

const fetchPriceHistoryForItems = async () => {
  for (const item of store.items) {
    try {
      const response = await auctionApi.getPriceHistory(item.id)
      priceHistoryMap.value.set(item.id, response.data)
    } catch (e) {
      priceHistoryMap.value.set(item.id, [])
    }
  }
}

const loadData = async () => {
  loading.value = true
  await store.fetchActiveItems()
  await fetchPriceHistoryForItems()
  loading.value = false
}

const refreshData = async () => {
  await loadData()
}

watch(priceUpdates, (updates) => {
  updates.forEach((message, itemId) => {
    store.updateItemPrice(message)
    
    const history = priceHistoryMap.value.get(itemId) || []
    history.push({
      id: Date.now(),
      itemId: message.itemId,
      price: message.newPrice,
      timestamp: message.timestamp,
    })
    priceHistoryMap.value.set(itemId, history)
    
    updatingItems.value.add(itemId)
    setTimeout(() => {
      updatingItems.value.delete(itemId)
    }, 1000)
  })
}, { deep: true })

onMounted(() => {
  loadData()
  connect()
})
</script>

<template>
  <div class="home-page min-h-screen bg-gradient-to-br from-gray-50 to-green-50">
    <header class="header">
      <div class="header-content max-w-7xl mx-auto px-6">
        <div class="logo">
          <ShoppingBag class="w-8 h-8 text-green-500" />
          <span class="logo-text">鲜淘优选</span>
        </div>
        <nav class="nav">
          <a href="/" class="nav-link active">拍卖大厅</a>
          <a href="/orders" class="nav-link">我的订单</a>
        </nav>
      </div>
    </header>
    
    <section class="hero-section">
      <div class="max-w-7xl mx-auto px-6">
        <div class="hero-content">
          <div class="hero-badge">
            <Zap class="w-4 h-4" />
            <span>荷兰式拍卖 · 价格实时递减</span>
          </div>
          <h1 class="hero-title">
            临期好物 <span class="text-green-500">低价抢购</span>
          </h1>
          <p class="hero-subtitle">
            每5分钟自动降价，手快有手慢无！<br>
            锁定后3分钟内前往自提柜扫码取货
          </p>
          <div class="hero-stats">
            <div class="stat">
              <span class="stat-value">{{ store.items.length }}</span>
              <span class="stat-label">在售商品</span>
            </div>
            <div class="stat-divider"></div>
            <div class="stat">
              <span class="stat-value" :class="{ 'text-green-500': connected }">
                {{ connected ? '已连接' : '连接中' }}
              </span>
              <span class="stat-label">实时价格</span>
            </div>
          </div>
        </div>
      </div>
    </section>
    
    <section class="items-section max-w-7xl mx-auto px-6 py-12">
      <div class="section-header flex items-center justify-between mb-8">
        <div>
          <h2 class="text-2xl font-bold text-gray-800">正在拍卖</h2>
          <p class="text-gray-500 mt-1">价格每5分钟自动下调</p>
        </div>
        <button 
          class="refresh-btn flex items-center gap-2 px-4 py-2 bg-white rounded-xl shadow-sm hover:shadow-md transition-all"
          @click="refreshData"
          :disabled="loading"
        >
          <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': loading }" />
          <span class="text-sm font-medium text-gray-600">刷新</span>
        </button>
      </div>
      
      <div v-if="loading" class="loading-state">
        <div class="spinner"></div>
        <p class="text-gray-500 mt-4">加载商品中...</p>
      </div>
      
      <div v-else-if="store.items.length === 0" class="empty-state">
        <ShoppingBag class="w-16 h-16 text-gray-300 mb-4" />
        <p class="text-gray-500">暂无正在拍卖的商品</p>
      </div>
      
      <div v-else class="items-grid">
        <AuctionItemCard
          v-for="item in store.items"
          :key="item.id"
          :item="item"
          :price-history="priceHistoryMap.get(item.id) || []"
          :is-updating="updatingItems.has(item.id)"
        />
      </div>
    </section>
    
    <footer class="footer py-8 text-center text-gray-400 text-sm">
      <p>© 2024 鲜淘优选 · 社区自提柜临期食品拍卖平台</p>
    </footer>
  </div>
</template>

<style scoped>
.header {
  background: rgba(255, 255, 255, 0.8);
  backdrop-filter: blur(20px);
  border-bottom: 1px solid rgba(0, 0, 0, 0.05);
  position: sticky;
  top: 0;
  z-index: 100;
}

.header-content {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 72px;
}

.logo {
  display: flex;
  align-items: center;
  gap: 10px;
}

.logo-text {
  font-size: 22px;
  font-weight: 800;
  background: linear-gradient(135deg, #22c55e, #16a34a);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.nav {
  display: flex;
  gap: 32px;
}

.nav-link {
  color: #6b7280;
  font-weight: 500;
  padding: 8px 0;
  position: relative;
  transition: color 0.2s;
}

.nav-link:hover {
  color: #374151;
}

.nav-link.active {
  color: #22c55e;
}

.nav-link.active::after {
  content: '';
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  height: 2px;
  background: #22c55e;
  border-radius: 1px;
}

.hero-section {
  padding: 80px 0 60px;
}

.hero-content {
  text-align: center;
}

.hero-badge {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  background: linear-gradient(135deg, #dcfce7, #bbf7d0);
  color: #166534;
  padding: 8px 16px;
  border-radius: 20px;
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 24px;
}

.hero-title {
  font-size: 56px;
  font-weight: 800;
  color: #1f2937;
  line-height: 1.1;
  margin-bottom: 20px;
}

.hero-subtitle {
  font-size: 18px;
  color: #6b7280;
  line-height: 1.6;
  margin-bottom: 40px;
}

.hero-stats {
  display: inline-flex;
  align-items: center;
  gap: 32px;
  background: white;
  padding: 20px 40px;
  border-radius: 20px;
  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.06);
}

.stat {
  text-align: center;
}

.stat-value {
  display: block;
  font-size: 28px;
  font-weight: 800;
  color: #1f2937;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 13px;
  color: #9ca3af;
}

.stat-divider {
  width: 1px;
  height: 40px;
  background: #e5e7eb;
}

.section-header h2 {
  font-size: 28px;
  font-weight: 800;
}

.items-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 24px;
}

.loading-state,
.empty-state {
  text-align: center;
  padding: 80px 0;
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
