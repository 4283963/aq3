import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { 
  AuctionItem, PriceHistory, AuctionOrder, PriceUpdateMessage,
  PriceReservation, SystemNotification, NotificationMessage, CreateReservationRequest
} from '@/types'
import { auctionApi, reservationApi, notificationApi } from '@/api'

export const useAuctionStore = defineStore('auction', () => {
  const items = ref<AuctionItem[]>([])
  const selectedItem = ref<AuctionItem | null>(null)
  const priceHistory = ref<PriceHistory[]>([])
  const userOrders = ref<AuctionOrder[]>([])
  const userReservations = ref<PriceReservation[]>([])
  const notifications = ref<SystemNotification[]>([])
  const unreadCount = ref(0)
  const userId = ref(1)
  
  const activeItems = computed(() => 
    items.value.filter(item => item.status === 'ACTIVE')
  )
  
  const fetchActiveItems = async () => {
    try {
      const response = await auctionApi.getActiveItems()
      items.value = response.data
    } catch (error) {
      console.error('获取商品列表失败', error)
    }
  }
  
  const fetchItemDetail = async (id: number) => {
    try {
      const response = await auctionApi.getItemById(id)
      selectedItem.value = response.data
    } catch (error) {
      console.error('获取商品详情失败', error)
    }
  }
  
  const fetchPriceHistory = async (itemId: number) => {
    try {
      const response = await auctionApi.getPriceHistory(itemId)
      priceHistory.value = response.data
    } catch (error) {
      console.error('获取价格历史失败', error)
    }
  }
  
  const fetchUserOrders = async () => {
    try {
      const response = await auctionApi.getUserOrders(userId.value)
      userOrders.value = response.data
    } catch (error) {
      console.error('获取订单列表失败', error)
    }
  }
  
  const createReservation = async (itemId: number, targetPrice: number) => {
    try {
      const request: CreateReservationRequest = {
        itemId,
        userId: userId.value,
        targetPrice,
      }
      const response = await reservationApi.createReservation(request)
      if (response.data.success) {
        await fetchUserReservations()
      }
      return response.data
    } catch (error: any) {
      console.error('创建预约失败', error)
      return { success: false, message: error.response?.data?.message || '预约失败' }
    }
  }
  
  const fetchUserReservations = async (status?: string) => {
    try {
      const response = await reservationApi.getUserReservations(userId.value, status)
      if (response.data.success) {
        userReservations.value = response.data.data
      }
    } catch (error) {
      console.error('获取预约列表失败', error)
    }
  }
  
  const cancelReservation = async (reservationId: number) => {
    try {
      const response = await reservationApi.cancelReservation(reservationId, userId.value)
      if (response.data.success) {
        await fetchUserReservations()
      }
      return response.data
    } catch (error) {
      console.error('取消预约失败', error)
      throw error
    }
  }
  
  const fetchNotifications = async (unreadOnly = false) => {
    try {
      const response = await notificationApi.getUserNotifications(userId.value, unreadOnly)
      if (response.data.success) {
        notifications.value = response.data.data
        unreadCount.value = response.data.unreadCount
      }
    } catch (error) {
      console.error('获取通知列表失败', error)
    }
  }
  
  const fetchUnreadCount = async () => {
    try {
      const response = await notificationApi.getUnreadCount(userId.value)
      if (response.data.success) {
        unreadCount.value = response.data.count
      }
    } catch (error) {
      console.error('获取未读数量失败', error)
    }
  }
  
  const markNotificationAsRead = async (notificationId: number) => {
    try {
      const response = await notificationApi.markAsRead(notificationId, userId.value)
      if (response.data.success) {
        const notification = notifications.value.find(n => n.id === notificationId)
        if (notification) {
          notification.isRead = true
        }
        await fetchUnreadCount()
      }
      return response.data
    } catch (error) {
      console.error('标记已读失败', error)
      throw error
    }
  }
  
  const markAllNotificationsAsRead = async () => {
    try {
      const response = await notificationApi.markAllAsRead(userId.value)
      if (response.data.success) {
        notifications.value.forEach(n => n.isRead = true)
        unreadCount.value = 0
      }
      return response.data
    } catch (error) {
      console.error('全部标记已读失败', error)
      throw error
    }
  }
  
  const updateItemPrice = (message: PriceUpdateMessage) => {
    const item = items.value.find(i => i.id === message.itemId)
    if (item) {
      item.currentPrice = message.newPrice
    }
    if (selectedItem.value?.id === message.itemId) {
      selectedItem.value.currentPrice = message.newPrice
    }
  }
  
  const handleNotificationMessage = (message: NotificationMessage) => {
    const newNotification: SystemNotification = {
      ...message,
      isRead: false,
    }
    notifications.value.unshift(newNotification)
    unreadCount.value++
  }
  
  const lockItem = async (itemId: number) => {
    try {
      const response = await auctionApi.lockItem({
        itemId,
        userId: userId.value,
      })
      return response.data
    } catch (error) {
      console.error('锁单失败', error)
      throw error
    }
  }
  
  return {
    items,
    selectedItem,
    priceHistory,
    userOrders,
    userReservations,
    notifications,
    unreadCount,
    userId,
    activeItems,
    fetchActiveItems,
    fetchItemDetail,
    fetchPriceHistory,
    fetchUserOrders,
    createReservation,
    fetchUserReservations,
    cancelReservation,
    fetchNotifications,
    fetchUnreadCount,
    markNotificationAsRead,
    markAllNotificationsAsRead,
    updateItemPrice,
    handleNotificationMessage,
    lockItem,
  }
})
