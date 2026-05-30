<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Clock, ShoppingCart, Tag, Zap } from 'lucide-vue-next'
import type { AuctionItem, PriceHistory } from '@/types'
import MiniPriceChart from './MiniPriceChart.vue'

interface Props {
  item: AuctionItem
  priceHistory: PriceHistory[]
  isUpdating?: boolean
}

const props = defineProps<Props>()

const router = useRouter()
const isHovered = ref(false)

const discount = computed(() => {
  const discountAmount = ((props.item.originalPrice - props.item.currentPrice) / props.item.originalPrice * 100)
  return discountAmount.toFixed(1)
})

const timeRemaining = computed(() => {
  const expire = new Date(props.item.expireTime).getTime()
  const now = Date.now()
  const diff = expire - now
  
  if (diff <= 0) return '已过期'
  
  const hours = Math.floor(diff / (1000 * 60 * 60))
  const minutes = Math.floor((diff % (1000 * 60 * 60)) / (1000 * 60))
  
  if (hours > 0) {
    return `剩余 ${hours}小时${minutes}分钟`
  }
  return `剩余 ${minutes}分钟`
})

const isUrgent = computed(() => {
  const expire = new Date(props.item.expireTime).getTime()
  const now = Date.now()
  return (expire - now) < 1000 * 60 * 60 * 2
})

const goToDetail = () => {
  router.push(`/item/${props.item.id}`)
}
</script>

<template>
  <div 
    class="auction-card group cursor-pointer"
    :class="{ 
      'urgent': isUrgent,
      'price-updating': isUpdating
    }"
    @mouseenter="isHovered = true"
    @mouseleave="isHovered = false"
    @click="goToDetail"
  >
    <div class="card-image relative">
      <img :src="item.imageUrl" :alt="item.name" class="w-full h-48 object-cover" />
      
      <div class="absolute top-3 left-3 flex gap-2">
        <div class="discount-badge">
          <Tag class="w-3 h-3" />
          <span>-{{ discount }}%</span>
        </div>
      </div>
      
      <div class="absolute top-3 right-3">
        <div class="stock-badge" :class="{ 'low': item.stock <= 2 }">
          库存 {{ item.stock }}
        </div>
      </div>
      
      <div class="absolute inset-0 bg-gradient-to-t from-black/40 to-transparent opacity-0 group-hover:opacity-100 transition-opacity duration-300 flex items-end">
        <div class="p-4 w-full">
          <button class="w-full bg-white text-green-600 font-bold py-3 rounded-xl shadow-lg flex items-center justify-center gap-2 hover:bg-green-50 transition-colors">
            <Zap class="w-5 h-5" />
            立即抢购
          </button>
        </div>
      </div>
    </div>
    
    <div class="card-content p-4">
      <h3 class="font-bold text-gray-800 text-lg mb-2 truncate">{{ item.name }}</h3>
      <p class="text-gray-500 text-sm mb-3 line-clamp-2 h-10">{{ item.description }}</p>
      
      <div class="mb-3">
        <MiniPriceChart :price-history="priceHistory" :current-price="item.currentPrice" />
      </div>
      
      <div class="price-section flex items-baseline gap-2 mb-3">
        <span class="current-price">¥{{ item.currentPrice.toFixed(2) }}</span>
        <span class="original-price">¥{{ item.originalPrice.toFixed(2) }}</span>
      </div>
      
      <div class="time-section flex items-center gap-2" :class="{ 'text-red-500': isUrgent }">
        <Clock class="w-4 h-4" />
        <span class="text-sm font-medium">{{ timeRemaining }}</span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.auction-card {
  background: white;
  border-radius: 20px;
  overflow: hidden;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.06);
  transition: all 0.3s ease;
}

.auction-card:hover {
  transform: translateY(-8px);
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.12);
}

.auction-card.urgent {
  border: 2px solid #f97316;
  animation: pulse-border 2s infinite;
}

@keyframes pulse-border {
  0%, 100% {
    box-shadow: 0 0 0 0 rgba(249, 115, 22, 0.4);
  }
  50% {
    box-shadow: 0 0 0 10px rgba(249, 115, 22, 0);
  }
}

.price-updating .current-price {
  animation: price-flash 0.5s ease;
}

@keyframes price-flash {
  0%, 100% {
    color: #22c55e;
    transform: scale(1);
  }
  50% {
    color: #f97316;
    transform: scale(1.1);
  }
}

.card-image {
  position: relative;
  overflow: hidden;
}

.discount-badge {
  display: flex;
  align-items: center;
  gap: 4px;
  background: linear-gradient(135deg, #ef4444, #f97316);
  color: white;
  padding: 6px 12px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 600;
  box-shadow: 0 2px 8px rgba(239, 68, 68, 0.3);
}

.stock-badge {
  background: rgba(255, 255, 255, 0.95);
  color: #22c55e;
  padding: 4px 10px;
  border-radius: 12px;
  font-size: 11px;
  font-weight: 600;
}

.stock-badge.low {
  color: #ef4444;
}

.current-price {
  font-size: 28px;
  font-weight: 800;
  color: #22c55e;
  font-family: 'SF Mono', 'Monaco', 'Consolas', monospace;
  transition: all 0.3s ease;
}

.original-price {
  font-size: 14px;
  color: #9ca3af;
  text-decoration: line-through;
}

.time-section {
  color: #6b7280;
}
</style>
