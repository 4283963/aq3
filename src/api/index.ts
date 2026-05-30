import axios from 'axios'
import type { 
  AuctionItem, PriceHistory, LockRequest, LockResponse, AuctionOrder,
  PriceReservation, CreateReservationRequest, SystemNotification
} from '@/types'

const api = axios.create({
  baseURL: '/api',
  timeout: 10000,
})

export const auctionApi = {
  getItems: (page = 0, size = 10, status?: string) => 
    api.get('/auction/items', { params: { page, size, status } }),
  
  getActiveItems: () => 
    api.get<AuctionItem[]>('/auction/items/active'),
  
  getItemById: (id: number) => 
    api.get<AuctionItem>(`/auction/items/${id}`),
  
  getPriceHistory: (itemId: number) => 
    api.get<PriceHistory[]>(`/auction/items/${itemId}/price-history`),
  
  lockItem: (data: LockRequest) => 
    api.post<LockResponse>('/auction/lock', data),
  
  confirmPickup: (orderId: number, pickupCode: string) => 
    api.post(`/auction/orders/${orderId}/pickup`, null, { params: { pickupCode } }),
  
  getUserOrders: (userId: number, status?: string) => 
    api.get<AuctionOrder[]>('/auction/orders', { params: { userId, status } }),
}

export const reservationApi = {
  createReservation: (data: CreateReservationRequest) =>
    api.post<{ success: boolean; message: string; data: PriceReservation }>('/reservation', data),
  
  getUserReservations: (userId: number, status?: string) =>
    api.get<{ success: boolean; data: PriceReservation[] }>(`/reservation/user/${userId}`, { params: { status } }),
  
  getUserReservationForItem: (itemId: number, userId: number) =>
    api.get<{ success: boolean; data: PriceReservation | null }>(`/reservation/item/${itemId}/user/${userId}`),
  
  cancelReservation: (reservationId: number, userId: number) =>
    api.delete<{ success: boolean; message: string }>(`/reservation/${reservationId}`, { params: { userId } }),
}

export const notificationApi = {
  getUserNotifications: (userId: number, unreadOnly = false) =>
    api.get<{ success: boolean; data: SystemNotification[]; unreadCount: number }>(`/notifications/user/${userId}`, { params: { unreadOnly } }),
  
  getUnreadCount: (userId: number) =>
    api.get<{ success: boolean; count: number }>(`/notifications/user/${userId}/unread-count`),
  
  markAsRead: (notificationId: number, userId: number) =>
    api.put<{ success: boolean; message: string }>(`/notifications/${notificationId}/read`, null, { params: { userId } }),
  
  markAllAsRead: (userId: number) =>
    api.put<{ success: boolean; message: string }>('/notifications/read-all', null, { params: { userId } }),
}

export default api
