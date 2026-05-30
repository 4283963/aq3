<template>
  <div class="relative">
    <button
      @click="togglePanel"
      class="relative p-2 text-gray-600 hover:text-orange-500 hover:bg-orange-50 rounded-xl transition-colors"
    >
      <Bell class="w-6 h-6" />
      <span
        v-if="store.unreadCount > 0"
        class="absolute -top-1 -right-1 min-w-[20px] h-5 px-1 bg-red-500 text-white text-xs font-bold rounded-full flex items-center justify-center animate-pulse"
      >
        {{ store.unreadCount > 99 ? '99+' : store.unreadCount }}
      </span>
    </button>
    
    <Transition name="slide">
      <div
        v-if="isOpen"
        class="absolute right-0 top-full mt-3 w-96 bg-white rounded-2xl shadow-2xl border border-gray-100 z-50 overflow-hidden"
      >
        <div class="p-4 border-b border-gray-100 bg-gradient-to-r from-orange-50 to-amber-50">
          <div class="flex items-center justify-between">
            <h3 class="font-bold text-gray-800 flex items-center gap-2">
              <Bell class="w-5 h-5 text-orange-500" />
              消息通知
            </h3>
            <button
              v-if="store.unreadCount > 0"
              @click="markAllAsRead"
              class="text-sm text-orange-500 hover:text-orange-600 font-medium"
            >
              全部已读
            </button>
          </div>
        </div>
        
        <div class="max-h-[400px] overflow-y-auto">
          <div v-if="loading" class="p-8 text-center">
            <Loader2 class="w-8 h-8 text-orange-500 animate-spin mx-auto" />
            <p class="text-gray-500 mt-2">加载中...</p>
          </div>
          
          <div v-else-if="store.notifications.length === 0" class="p-8 text-center">
            <div class="w-16 h-16 bg-gray-100 rounded-full flex items-center justify-center mx-auto mb-3">
              <Inbox class="w-8 h-8 text-gray-400" />
            </div>
            <p class="text-gray-500">暂无通知</p>
          </div>
          
          <div v-else>
            <div
              v-for="notification in store.notifications"
              :key="notification.id"
              @click="handleNotificationClick(notification)"
              :class="[
                'p-4 border-b border-gray-50 hover:bg-orange-50/50 cursor-pointer transition-colors',
                !notification.isRead && 'bg-orange-50/30'
              ]"
            >
              <div class="flex items-start gap-3">
                <div :class="[
                  'w-10 h-10 rounded-xl flex items-center justify-center flex-shrink-0',
                  getNotificationIconBg(notification.type)
                ]">
                  <component :is="getNotificationIcon(notification.type)" class="w-5 h-5 text-white" />
                </div>
                <div class="flex-1 min-w-0">
                  <div class="flex items-start justify-between gap-2">
                    <h4 class="font-semibold text-gray-800 text-sm truncate">{{ notification.title }}</h4>
                    <span
                      v-if="!notification.isRead"
                      class="w-2 h-2 bg-orange-500 rounded-full flex-shrink-0 mt-1.5"
                    />
                  </div>
                  <p class="text-sm text-gray-600 mt-1 line-clamp-2">{{ notification.content }}</p>
                  <p class="text-xs text-gray-400 mt-2">{{ formatTime(notification.createTime) }}</p>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </Transition>
    
    <div v-if="isOpen" class="fixed inset-0 z-40" @click="isOpen = false" />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import { Bell, Loader2, Inbox, Tag, Clock, ShoppingCart, AlertCircle } from 'lucide-vue-next'
import { useAuctionStore } from '@/stores/auction'
import type { SystemNotification, NotificationType } from '@/types'

const store = useAuctionStore()

const isOpen = ref(false)
const loading = ref(false)

const togglePanel = async () => {
  isOpen.value = !isOpen.value
  if (isOpen.value) {
    loading.value = true
    try {
      await store.fetchNotifications()
    } finally {
      loading.value = false
    }
  }
}

const markAllAsRead = async () => {
  await store.markAllNotificationsAsRead()
}

const handleNotificationClick = async (notification: SystemNotification) => {
  if (!notification.isRead) {
    await store.markNotificationAsRead(notification.id)
  }
}

const getNotificationIcon = (type: NotificationType) => {
  switch (type) {
    case 'PRICE_REACHED': return Tag
    case 'RESERVATION_EXPIRED': return Clock
    case 'ORDER_REMINDER': return ShoppingCart
    default: return AlertCircle
  }
}

const getNotificationIconBg = (type: NotificationType) => {
  switch (type) {
    case 'PRICE_REACHED': return 'bg-gradient-to-br from-green-400 to-emerald-500'
    case 'RESERVATION_EXPIRED': return 'bg-gradient-to-br from-amber-400 to-orange-500'
    case 'ORDER_REMINDER': return 'bg-gradient-to-br from-blue-400 to-indigo-500'
    default: return 'bg-gradient-to-br from-gray-400 to-gray-600'
  }
}

const formatTime = (time: string) => {
  const date = new Date(time)
  const now = new Date()
  const diff = now.getTime() - date.getTime()
  
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return `${Math.floor(diff / 60000)} 分钟前`
  if (diff < 86400000) return `${Math.floor(diff / 3600000)} 小时前`
  return date.toLocaleDateString('zh-CN', { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' })
}

onMounted(() => {
  store.fetchUnreadCount()
})

watch(() => store.unreadCount, (newCount) => {
  if (newCount > 0 && !isOpen.value) {
    console.log('有新通知:', newCount)
  }
})
</script>

<style scoped>
.slide-enter-active,
.slide-leave-active {
  transition: all 0.2s ease-out;
}

.slide-enter-from,
.slide-leave-to {
  opacity: 0;
  transform: translateY(-10px);
}
</style>
