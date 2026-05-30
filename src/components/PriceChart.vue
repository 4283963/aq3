<script setup lang="ts">
import { ref, onMounted, watch, onUnmounted, computed } from 'vue'
import * as echarts from 'echarts'
import type { PriceHistory, PriceUpdateMessage } from '@/types'

interface Props {
  priceHistory: PriceHistory[]
  currentPrice: number
  originalPrice: number
  minPrice: number
  height?: string
}

const props = withDefaults(defineProps<Props>(), {
  height: '300px',
})

const emit = defineEmits<{
  (e: 'priceUpdate', data: PriceUpdateMessage): void
}>()

const chartRef = ref<HTMLDivElement | null>(null)
let chartInstance: echarts.ECharts | null = null

const chartData = computed(() => {
  const data = props.priceHistory.map(h => ({
    time: new Date(h.timestamp).toLocaleTimeString('zh-CN', { 
      hour: '2-digit', 
      minute: '2-digit',
      second: '2-digit'
    }),
    price: h.price,
  }))
  
  if (props.priceHistory.length === 0) {
    data.push({
      time: new Date().toLocaleTimeString('zh-CN', { 
        hour: '2-digit', 
        minute: '2-digit',
        second: '2-digit'
      }),
      price: props.currentPrice,
    })
  }
  
  return data
})

const initChart = () => {
  if (!chartRef.value) return
  
  chartInstance = echarts.init(chartRef.value)
  
  const option: echarts.EChartsOption = {
    backgroundColor: 'transparent',
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      top: '10%',
      containLabel: true,
    },
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(255, 255, 255, 0.95)',
      borderColor: '#e5e7eb',
      borderWidth: 1,
      textStyle: {
        color: '#1f2937',
        fontSize: 14,
      },
      formatter: (params: any) => {
        const data = params[0]
        return `<div style="padding: 8px;">
          <div style="font-weight: 600; margin-bottom: 4px;">${data.axisValue}</div>
          <div style="color: #22c55e; font-size: 18px; font-weight: 700;">¥${data.value.toFixed(2)}</div>
        </div>`
      },
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: chartData.value.map(d => d.time),
      axisLine: {
        lineStyle: {
          color: '#d1d5db',
        },
      },
      axisLabel: {
        color: '#6b7280',
        fontSize: 12,
      },
      axisTick: {
        show: false,
      },
    },
    yAxis: {
      type: 'value',
      min: (value: any) => Math.floor(value.min * 0.9),
      max: (value: any) => Math.ceil(value.max * 1.1),
      axisLine: {
        show: false,
      },
      axisTick: {
        show: false,
      },
      axisLabel: {
        color: '#6b7280',
        fontSize: 12,
        formatter: (value: number) => `¥${value}`,
      },
      splitLine: {
        lineStyle: {
          color: '#f3f4f6',
          type: 'dashed',
        },
      },
    },
    series: [
      {
        name: '价格',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 8,
        showSymbol: true,
        lineStyle: {
          width: 3,
          color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
            { offset: 0, color: '#22c55e' },
            { offset: 1, color: '#16a34a' },
          ]),
        },
        itemStyle: {
          color: '#22c55e',
          borderWidth: 2,
          borderColor: '#fff',
          shadowColor: 'rgba(34, 197, 94, 0.3)',
          shadowBlur: 10,
        },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(34, 197, 94, 0.3)' },
            { offset: 1, color: 'rgba(34, 197, 94, 0.02)' },
          ]),
        },
        data: chartData.value.map(d => d.price),
      },
    ],
    graphic: [
      {
        type: 'group',
        left: 'center',
        top: 10,
        children: [
          {
            type: 'text',
            left: 'center',
            top: 'middle',
            style: {
              text: '价格走势',
              fontSize: 16,
              fontWeight: 600,
              fill: '#374151',
            },
          },
        ],
      },
    ],
  }
  
  chartInstance.setOption(option)
}

const updateChart = () => {
  if (!chartInstance) return
  
  chartInstance.setOption({
    xAxis: {
      data: chartData.value.map(d => d.time),
    },
    series: [
      {
        data: chartData.value.map(d => d.price),
      },
    ],
  })
}

const handleResize = () => {
  chartInstance?.resize()
}

watch(() => props.priceHistory.length, () => {
  updateChart()
})

watch(() => props.currentPrice, () => {
  updateChart()
})

onMounted(() => {
  initChart()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  chartInstance?.dispose()
})
</script>

<template>
  <div class="price-chart-container">
    <div ref="chartRef" :style="{ height }" class="w-full"></div>
  </div>
</template>

<style scoped>
.price-chart-container {
  background: linear-gradient(135deg, #f0fdf4 0%, #ffffff 100%);
  border-radius: 16px;
  border: 1px solid #dcfce7;
  box-shadow: 0 4px 20px rgba(34, 197, 94, 0.08);
}
</style>
