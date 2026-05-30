export interface AuctionItem {
  id: number
  name: string
  description: string
  imageUrl: string
  originalPrice: number
  currentPrice: number
  minPrice: number
  stock: number
  status: 'ACTIVE' | 'LOCKED' | 'SOLD' | 'EXPIRED'
  expireTime: string
  createTime: string
  updateTime: string
  version: number
}

export interface PriceHistory {
  id: number
  itemId: number
  price: number
  timestamp: string
}

export interface LockRequest {
  itemId: number
  userId: number
}

export interface LockResponse {
  success: boolean
  orderId?: number
  price?: number
  pickupCode?: string
  lockerNumber?: string
  expireTime?: string
  message?: string
}

export interface AuctionOrder {
  id: number
  itemId: number
  userId: number
  price: number
  pickupCode: string
  lockerNumber: string
  status: 'LOCKED' | 'PICKED_UP' | 'EXPIRED' | 'CANCELLED'
  lockTime: string
  pickupExpireTime: string
  pickupTime?: string
}

export interface PriceUpdateMessage {
  itemId: number
  newPrice: number
  originalPrice: number
  discount: number
  timestamp: string
}

export type ReservationStatus = 'ACTIVE' | 'TRIGGERED' | 'EXPIRED' | 'CANCELLED'

export interface PriceReservation {
  id: number
  itemId: number
  userId: number
  targetPrice: number
  status: ReservationStatus
  notified: boolean
  notifyTime?: string
  createTime: string
  expireTime: string
  item?: AuctionItem
}

export type NotificationType = 'PRICE_REACHED' | 'RESERVATION_EXPIRED' | 'ORDER_REMINDER' | 'SYSTEM_MESSAGE'

export interface SystemNotification {
  id: number
  userId: number
  type: NotificationType
  title: string
  content: string
  itemId?: number
  reservationId?: number
  isRead: boolean
  readTime?: string
  createTime: string
}

export interface NotificationMessage {
  id: number
  userId: number
  type: NotificationType
  title: string
  content: string
  itemId?: number
  reservationId?: number
  createTime: string
}

export interface CreateReservationRequest {
  itemId: number
  userId: number
  targetPrice: number
}
