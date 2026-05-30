<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { X, Clock, MapPin, QrCode, CheckCircle } from 'lucide-vue-next'
import type { LockResponse } from '@/types'

interface Props {
  visible: boolean
  lockResult: LockResponse | null
}

const props = defineProps<Props>()
const emit = defineEmits<{
  (e: 'close'): void
}>()

const countdown = ref(180)
let timer: number | null = null

const countdownDisplay = computed(() => {
  const minutes = Math.floor(countdown.value / 60)
  const seconds = countdown.value % 60
  return `${minutes}:${seconds.toString().padStart(2, '0')}`
})

const isUrgent = computed(() => countdown.value < 60)

const startCountdown = () => {
  if (timer) clearInterval(timer)
  countdown.value = 180
  timer = window.setInterval(() => {
    countdown.value--
    if (countdown.value <= 0) {
      if (timer) clearInterval(timer)
    }
  }, 1000)
}

const closeModal = () => {
  emit('close')
}

onMounted(() => {
  if (props.visible && props.lockResult?.success) {
    startCountdown()
  }
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<template>
  <Teleport to="body">
    <Transition name="modal">
      <div v-if="visible" class="modal-overlay" @click.self="closeModal">
        <div class="modal-content">
          <button class="close-btn" @click="closeModal">
            <X class="w-6 h-6" />
          </button>
          
          <div class="success-header">
            <div class="success-icon">
              <CheckCircle class="w-16 h-16 text-white" />
            </div>
            <h2 class="success-title">锁单成功！</h2>
            <p class="success-subtitle">请在3分钟内前往自提柜取货</p>
          </div>
          
          <div class="countdown-section" :class="{ urgent: isUrgent }">
            <div class="countdown-icon">
              <Clock class="w-8 h-8" />
            </div>
            <div class="countdown-time">{{ countdownDisplay }}</div>
            <div class="countdown-label">取货倒计时</div>
          </div>
          
          <div class="info-cards">
            <div class="info-card">
              <MapPin class="w-6 h-6 text-green-500" />
              <div class="info-content">
                <div class="info-label">柜号位置</div>
                <div class="info-value">{{ lockResult?.lockerNumber || 'A-01' }}</div>
              </div>
            </div>
            
            <div class="info-card">
              <QrCode class="w-6 h-6 text-green-500" />
              <div class="info-content">
                <div class="info-label">取货码</div>
                <div class="info-value code">{{ lockResult?.pickupCode || 'ABC123' }}</div>
              </div>
            </div>
          </div>
          
          <div class="price-info">
            <span class="price-label">成交价格</span>
            <span class="price-value">¥{{ lockResult?.price?.toFixed(2) || '0.00' }}</span>
          </div>
          
          <div class="qrcode-section">
            <div class="qrcode-placeholder">
              <div class="qrcode-pattern">
                <div class="qr-row" v-for="i in 7" :key="i">
                  <div class="qr-cell" :class="{ filled: (i + j) % 3 !== 0 }" v-for="j in 7" :key="j"></div>
                </div>
              </div>
              <p class="qrcode-hint">扫码开门取货</p>
            </div>
          </div>
          
          <button class="confirm-btn" @click="closeModal">
            我知道了
          </button>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.modal-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.6);
  backdrop-filter: blur(8px);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.modal-content {
  background: white;
  border-radius: 28px;
  padding: 40px;
  width: 90%;
  max-width: 420px;
  position: relative;
  animation: slideUp 0.3s ease;
}

@keyframes slideUp {
  from {
    opacity: 0;
    transform: translateY(30px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.close-btn {
  position: absolute;
  top: 20px;
  right: 20px;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: #f3f4f6;
  border: none;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s;
  color: #6b7280;
}

.close-btn:hover {
  background: #e5e7eb;
  color: #374151;
}

.success-header {
  text-align: center;
  margin-bottom: 32px;
}

.success-icon {
  width: 80px;
  height: 80px;
  background: linear-gradient(135deg, #22c55e, #16a34a);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 20px;
  animation: pulse 2s infinite;
}

@keyframes pulse {
  0%, 100% {
    box-shadow: 0 0 0 0 rgba(34, 197, 94, 0.4);
  }
  50% {
    box-shadow: 0 0 0 20px rgba(34, 197, 94, 0);
  }
}

.success-title {
  font-size: 28px;
  font-weight: 800;
  color: #1f2937;
  margin-bottom: 8px;
}

.success-subtitle {
  color: #6b7280;
  font-size: 15px;
}

.countdown-section {
  background: linear-gradient(135deg, #f0fdf4, #dcfce7);
  border-radius: 20px;
  padding: 24px;
  text-align: center;
  margin-bottom: 24px;
  border: 2px solid #bbf7d0;
}

.countdown-section.urgent {
  background: linear-gradient(135deg, #fef2f2, #fee2e2);
  border-color: #fecaca;
  animation: urgent-pulse 1s infinite;
}

@keyframes urgent-pulse {
  0%, 100% {
    box-shadow: 0 0 0 0 rgba(239, 68, 68, 0.3);
  }
  50% {
    box-shadow: 0 0 0 10px rgba(239, 68, 68, 0);
  }
}

.countdown-icon {
  display: inline-flex;
  margin-bottom: 8px;
  color: #22c55e;
}

.countdown-section.urgent .countdown-icon {
  color: #ef4444;
}

.countdown-time {
  font-size: 48px;
  font-weight: 800;
  font-family: 'SF Mono', 'Monaco', monospace;
  color: #22c55e;
  line-height: 1;
  margin-bottom: 4px;
}

.countdown-section.urgent .countdown-time {
  color: #ef4444;
}

.countdown-label {
  font-size: 13px;
  color: #6b7280;
}

.info-cards {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
}

.info-card {
  flex: 1;
  background: #f9fafb;
  border-radius: 16px;
  padding: 16px;
  display: flex;
  align-items: center;
  gap: 12px;
}

.info-content {
  flex: 1;
}

.info-label {
  font-size: 12px;
  color: #9ca3af;
  margin-bottom: 4px;
}

.info-value {
  font-size: 18px;
  font-weight: 700;
  color: #1f2937;
}

.info-value.code {
  font-family: 'SF Mono', monospace;
  letter-spacing: 2px;
}

.price-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  background: linear-gradient(135deg, #22c55e, #16a34a);
  border-radius: 16px;
  margin-bottom: 24px;
}

.price-label {
  color: rgba(255, 255, 255, 0.9);
  font-size: 14px;
}

.price-value {
  color: white;
  font-size: 28px;
  font-weight: 800;
  font-family: 'SF Mono', monospace;
}

.qrcode-section {
  display: flex;
  justify-content: center;
  margin-bottom: 28px;
}

.qrcode-placeholder {
  width: 160px;
  height: 160px;
  background: white;
  border: 2px dashed #d1d5db;
  border-radius: 16px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.qrcode-pattern {
  display: flex;
  flex-direction: column;
  gap: 2px;
  margin-bottom: 8px;
}

.qr-row {
  display: flex;
  gap: 2px;
}

.qr-cell {
  width: 12px;
  height: 12px;
  border-radius: 2px;
}

.qr-cell.filled {
  background: #1f2937;
}

.qrcode-hint {
  font-size: 12px;
  color: #9ca3af;
}

.confirm-btn {
  width: 100%;
  padding: 16px;
  background: linear-gradient(135deg, #22c55e, #16a34a);
  color: white;
  border: none;
  border-radius: 14px;
  font-size: 16px;
  font-weight: 700;
  cursor: pointer;
  transition: all 0.2s;
}

.confirm-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 24px rgba(34, 197, 94, 0.3);
}

.confirm-btn:active {
  transform: translateY(0);
}
</style>
