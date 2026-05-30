import { ref, onUnmounted } from 'vue'
import { Client, type IMessage } from '@stomp/stompjs'
import SockJS from 'sockjs-client'
import type { PriceUpdateMessage, NotificationMessage } from '@/types'

export function useWebSocket() {
  const connected = ref(false)
  const priceUpdates = ref<Map<number, PriceUpdateMessage>>(new Map())
  const notifications = ref<NotificationMessage[]>([])
  const error = ref<string | null>(null)
  
  let client: Client | null = null
  const subscriptions = new Map<string, any>()
  let reconnectAttempts = 0
  const maxReconnectAttempts = 10
  let reconnectDelay = 3000
  let currentUserId: number | null = null
  
  const connect = (userId?: number) => {
    if (client && connected.value) {
      if (userId && userId !== currentUserId) {
        currentUserId = userId
        subscribeToNotifications(userId)
      }
      return
    }
    
    if (userId) {
      currentUserId = userId
    }
    
    const socket = new SockJS('/ws')
    
    client = new Client({
      webSocketFactory: () => socket as any,
      reconnectDelay: reconnectDelay,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      connectionTimeout: 10000,
      debug: (str) => {
        if (str.includes('heartbeat')) return
        console.log('[STOMP]', str)
      },
      onConnect: () => {
        connected.value = true
        error.value = null
        reconnectAttempts = 0
        reconnectDelay = 3000
        console.log('WebSocket连接成功')
        subscribeToAllPrices()
        if (currentUserId) {
          subscribeToNotifications(currentUserId)
        }
      },
      onDisconnect: () => {
        connected.value = false
        console.log('WebSocket连接断开')
      },
      onStompError: (frame) => {
        error.value = frame.headers['message'] || 'WebSocket连接错误'
        console.error('STOMP错误:', frame)
        handleReconnect()
      },
      onWebSocketClose: () => {
        connected.value = false
        console.log('WebSocket关闭，尝试重连...')
        handleReconnect()
      },
      onWebSocketError: (event) => {
        error.value = 'WebSocket连接错误'
        console.error('WebSocket错误:', event)
      },
    })
    
    client.activate()
  }
  
  const handleReconnect = () => {
    if (reconnectAttempts >= maxReconnectAttempts) {
      console.error('达到最大重连次数，停止重连')
      return
    }
    reconnectAttempts++
    reconnectDelay = Math.min(reconnectDelay * 1.5, 30000)
    console.log(`重连尝试 ${reconnectAttempts}/${maxReconnectAttempts}，延迟 ${reconnectDelay}ms`)
  }
  
  const subscribeToAllPrices = () => {
    if (!client || !connected.value) return
    
    if (subscriptions.has('all')) {
      subscriptions.get('all')?.unsubscribe()
    }
    
    const subscription = client.subscribe('/topic/prices', (message: IMessage) => {
      try {
        const data: PriceUpdateMessage = JSON.parse(message.body)
        priceUpdates.value.set(data.itemId, data)
      } catch (e) {
        console.error('解析价格更新消息失败', e)
      }
    })
    subscriptions.set('all', subscription)
  }
  
  const subscribeToItemPrice = (itemId: number, callback: (data: PriceUpdateMessage) => void) => {
    if (!client || !connected.value) return
    
    const key = `item-${itemId}`
    if (subscriptions.has(key)) {
      subscriptions.get(key)?.unsubscribe()
    }
    
    const subscription = client.subscribe(`/topic/price/${itemId}`, (message: IMessage) => {
      try {
        const data: PriceUpdateMessage = JSON.parse(message.body)
        callback(data)
      } catch (e) {
        console.error('解析商品价格更新消息失败', e)
      }
    })
    subscriptions.set(key, subscription)
  }
  
  const subscribeToNotifications = (userId: number) => {
    if (!client || !connected.value) return
    
    const key = `notification-${userId}`
    if (subscriptions.has(key)) {
      subscriptions.get(key)?.unsubscribe()
    }
    
    const subscription = client.subscribe(`/topic/notification/${userId}`, (message: IMessage) => {
      try {
        const data: NotificationMessage = JSON.parse(message.body)
        notifications.value.unshift(data)
        if (notifications.value.length > 100) {
          notifications.value = notifications.value.slice(0, 100)
        }
        console.log('收到通知:', data)
      } catch (e) {
        console.error('解析通知消息失败', e)
      }
    })
    subscriptions.set(key, subscription)
  }
  
  const disconnect = () => {
    subscriptions.forEach((sub) => sub?.unsubscribe())
    subscriptions.clear()
    client?.deactivate()
    client = null
    connected.value = false
    reconnectAttempts = 0
    currentUserId = null
  }
  
  onUnmounted(() => {
    disconnect()
  })
  
  return {
    connected,
    priceUpdates,
    notifications,
    error,
    connect,
    disconnect,
    subscribeToItemPrice,
    subscribeToNotifications,
  }
}
