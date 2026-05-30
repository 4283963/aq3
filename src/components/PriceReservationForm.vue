<template>
  <div class="bg-gradient-to-r from-amber-50 to-orange-50 rounded-2xl p-6 border border-amber-200">
    <div class="flex items-center gap-3 mb-4">
      <div class="w-10 h-10 bg-gradient-to-br from-amber-400 to-orange-500 rounded-xl flex items-center justify-center">
        <Target class="w-5 h-5 text-white" />
      </div>
      <div>
        <h3 class="font-bold text-gray-800">心理价捡漏预约</h3>
        <p class="text-sm text-gray-500">设置期望价格，降价到目标时自动通知</p>
      </div>
    </div>
    
    <div v-if="existingReservation" class="mb-4 p-4 bg-white rounded-xl border border-amber-200">
      <div class="flex items-center justify-between">
        <div>
          <p class="text-sm text-gray-500">当前预约价格</p>
          <p class="text-2xl font-bold text-orange-600">¥{{ existingReservation.targetPrice.toFixed(2) }}</p>
        </div>
        <div class="text-right">
          <span :class="reservationStatusClass" class="inline-block px-3 py-1 rounded-full text-xs font-medium">
            {{ reservationStatusText }}
          </span>
        </div>
      </div>
      <button
        v-if="existingReservation.status === 'ACTIVE'"
        @click="cancelReservation"
        class="mt-3 w-full py-2 text-sm text-red-500 hover:bg-red-50 rounded-lg transition-colors"
      >
        取消预约
      </button>
    </div>
    
    <div v-else class="space-y-4">
      <div>
        <label class="block text-sm font-medium text-gray-700 mb-2">
          期望到手价（当前价：<span class="text-orange-600 font-bold">¥{{ currentPrice.toFixed(2) }}</span>）
        </label>
        <div class="relative">
          <span class="absolute left-4 top-1/2 -translate-y-1/2 text-gray-500 font-medium">¥</span>
          <input
            v-model.number="targetPrice"
            type="number"
            :min="minPrice"
            :max="currentPrice - 0.01"
            :step="0.01"
            class="w-full pl-10 pr-4 py-3 bg-white border-2 border-amber-200 rounded-xl focus:border-orange-400 focus:outline-none transition-colors text-lg font-medium"
            :placeholder="`最低 ${minPrice.toFixed(2)} 元`"
          />
        </div>
        <div class="mt-2">
          <input
            v-model.number="targetPrice"
            type="range"
            :min="minPrice"
            :max="currentPrice"
            :step="0.5"
            class="w-full h-2 bg-amber-200 rounded-lg appearance-none cursor-pointer accent-orange-500"
          />
          <div class="flex justify-between text-xs text-gray-500 mt-1">
            <span>¥{{ minPrice.toFixed(2) }}</span>
            <span>¥{{ ((minPrice + currentPrice) / 2).toFixed(2) }}</span>
            <span>¥{{ currentPrice.toFixed(2) }}</span>
          </div>
        </div>
      </div>
      
      <button
        @click="submitReservation"
        :disabled="!isValid || loading"
        class="w-full py-4 bg-gradient-to-r from-amber-500 to-orange-500 hover:from-amber-600 hover:to-orange-600 disabled:from-gray-300 disabled:to-gray-400 text-white font-bold rounded-xl transition-all transform hover:scale-[1.02] active:scale-[0.98] disabled:transform-none shadow-lg shadow-orange-200"
      >
        <span v-if="loading" class="flex items-center justify-center gap-2">
          <Loader2 class="w-5 h-5 animate-spin" />
          提交中...
        </span>
        <span v-else>
          <Bell class="w-5 h-5 inline-block mr-2" />
          预约提醒
        </span>
      </button>
    </div>
    
    <div class="mt-4 p-3 bg-white/60 rounded-xl">
      <p class="text-xs text-gray-500 flex items-start gap-2">
        <Info class="w-4 h-4 flex-shrink-0 mt-0.5 text-amber-500" />
        <span>价格每5分钟自动下调一次，当价格降到您设定的目标价时，系统会立即推送通知提醒您前来购买。</span>
      </p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { Target, Bell, Info, Loader2 } from 'lucide-vue-next'
import { useAuctionStore } from '@/stores/auction'
import type { PriceReservation } from '@/types'

const props = defineProps<{
  itemId: number
  currentPrice: number
  minPrice: number
  existingReservation: PriceReservation | null
}>()

const emit = defineEmits<{
  success: [reservation: PriceReservation]
  error: [message: string]
}>()

const store = useAuctionStore()

const targetPrice = ref(props.minPrice)
const loading = ref(false)

const isValid = computed(() => {
  return targetPrice.value >= props.minPrice && 
         targetPrice.value < props.currentPrice &&
         !isNaN(targetPrice.value)
})

const reservationStatusClass = computed(() => {
  if (!props.existingReservation) return ''
  switch (props.existingReservation.status) {
    case 'ACTIVE': return 'bg-green-100 text-green-700'
    case 'TRIGGERED': return 'bg-orange-100 text-orange-700'
    case 'EXPIRED': return 'bg-gray-100 text-gray-600'
    case 'CANCELLED': return 'bg-red-100 text-red-600'
    default: return 'bg-gray-100 text-gray-600'
  }
})

const reservationStatusText = computed(() => {
  if (!props.existingReservation) return ''
  switch (props.existingReservation.status) {
    case 'ACTIVE': return '等待降价'
    case 'TRIGGERED': return '已通知'
    case 'EXPIRED': return '已过期'
    case 'CANCELLED': return '已取消'
    default: return props.existingReservation.status
  }
})

watch(() => props.currentPrice, (newPrice) => {
  if (targetPrice.value >= newPrice) {
    targetPrice.value = Math.max(props.minPrice, newPrice - 1)
  }
})

const submitReservation = async () => {
  if (!isValid.value) return
  
  loading.value = true
  try {
    const result = await store.createReservation(props.itemId, targetPrice.value)
    if (result.success && 'data' in result) {
      emit('success', result.data)
    } else {
      emit('error', result.message)
    }
  } finally {
    loading.value = false
  }
}

const cancelReservation = async () => {
  if (!props.existingReservation) return
  
  loading.value = true
  try {
    await store.cancelReservation(props.existingReservation.id)
  } finally {
    loading.value = false
  }
}
</script>
