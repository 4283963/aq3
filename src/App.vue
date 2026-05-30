<script setup lang="ts">
import { RouterView, useRoute } from 'vue-router'
import { onMounted, watch, ref } from 'vue'
import { useAuctionStore } from '@/stores/auction'
import { useWebSocket } from '@/composables/useWebSocket'
import NotificationCenter from '@/components/NotificationCenter.vue'
import { ShoppingBag, Clock, Tag, Bell } from 'lucide-vue-next'

const store = useAuctionStore()
const { connect, priceUpdates, notifications, subscribeToItemPrice } = useWebSocket()
const route = useRoute()

const showNav = ref(true)

watch(() => route.path, (path) => {
  showNav.value = !path.startsWith('/item/')
})

onMounted(() => {
  connect(store.userId)
  
  store.fetchActiveItems()
  
  watch(priceUpdates, (updates) => {
    updates.forEach((message, itemId) => {
      store.updateItemPrice(message)
    })
  }, { deep: true })
  
  watch(notifications, (newNotifications) => {
    if (newNotifications.length > 0) {
      const latest = newNotifications[0]
      store.handleNotificationMessage(latest)
    }
  }, { deep: true })
})
</script>

<template>
  <div class="app">
    <header v-if="showNav" class="nav-header">
      <div class="nav-container">
        <a href="/" class="nav-logo">
          <div class="logo-icon">
            <Tag class="w-6 h-6 text-white" />
          </div>
          <span class="logo-text">鲜淘优选</span>
        </a>
        
        <nav class="nav-menu">
          <RouterLink to="/" class="nav-link" active-class="active">
            <ShoppingBag class="w-5 h-5" />
            <span>拍卖大厅</span>
          </RouterLink>
          <RouterLink to="/reservations" class="nav-link" active-class="active">
            <Tag class="w-5 h-5" />
            <span>价格预约</span>
          </RouterLink>
          <RouterLink to="/orders" class="nav-link" active-class="active">
            <Clock class="w-5 h-5" />
            <span>我的订单</span>
          </RouterLink>
        </nav>
        
        <div class="nav-actions">
          <NotificationCenter />
          <div class="user-avatar">
            <span>测</span>
          </div>
        </div>
      </div>
    </header>
    
    <main class="main-content">
      <RouterView />
    </main>
  </div>
</template>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

html {
  scroll-behavior: smooth;
}

body {
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
}

a {
  text-decoration: none;
  color: inherit;
}

button {
  font-family: inherit;
}

img {
  max-width: 100%;
  height: auto;
}

.app {
  min-height: 100vh;
  background: linear-gradient(135deg, #f8fafc 0%, #f0fdf4 100%);
}

.nav-header {
  position: sticky;
  top: 0;
  z-index: 50;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(20px);
  border-bottom: 1px solid #e5e7eb;
}

.nav-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 16px 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
}

.nav-logo {
  display: flex;
  align-items: center;
  gap: 12px;
  font-weight: 800;
  font-size: 20px;
  color: #1f2937;
}

.logo-icon {
  width: 44px;
  height: 44px;
  background: linear-gradient(135deg, #22c55e, #16a34a);
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4px 12px rgba(34, 197, 94, 0.3);
}

.logo-text {
  background: linear-gradient(135deg, #16a34a, #15803d);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.nav-menu {
  display: flex;
  gap: 8px;
}

.nav-link {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 20px;
  border-radius: 12px;
  color: #6b7280;
  font-weight: 600;
  transition: all 0.2s;
}

.nav-link:hover {
  background: #f3f4f6;
  color: #374151;
}

.nav-link.active {
  background: linear-gradient(135deg, #dcfce7, #bbf7d0);
  color: #16a34a;
}

.nav-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-avatar {
  width: 40px;
  height: 40px;
  background: linear-gradient(135deg, #f59e0b, #d97706);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-weight: 700;
  cursor: pointer;
  transition: transform 0.2s;
}

.user-avatar:hover {
  transform: scale(1.1);
}

.main-content {
  min-height: calc(100vh - 77px);
}
</style>
