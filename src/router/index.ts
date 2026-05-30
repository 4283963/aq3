import { createRouter, createWebHistory } from 'vue-router'
import HomePage from '@/pages/HomePage.vue'
import ItemDetailPage from '@/pages/ItemDetailPage.vue'
import OrdersPage from '@/pages/OrdersPage.vue'
import ReservationsPage from '@/pages/ReservationsPage.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      name: 'home',
      component: HomePage,
    },
    {
      path: '/item/:id',
      name: 'item-detail',
      component: ItemDetailPage,
      props: true,
    },
    {
      path: '/orders',
      name: 'orders',
      component: OrdersPage,
    },
    {
      path: '/reservations',
      name: 'reservations',
      component: ReservationsPage,
    },
  ],
})

export default router
