<template>
  <div class="sensor-grid">
    <div v-for="item in sensorList" :key="item.key" class="percentage-card"
      :style="{ backgroundColor: getCardColor(item.status) }">
      <svg class="progress-ring" viewBox="0 0 200 200">
        <circle class="progress-ring-bg" cx="100" cy="100" :r="radius" />
        <circle class="progress-ring-fill" cx="100" cy="100" :r="radius"
          :style="getRingStyle(item)" 
          transform="rotate(-90 100 100)" />
      </svg>

      <div class="card-content">
        <div class="gas-type">{{ item.label }}</div>
        <div class="percentage-value">{{ item.data }}{{ item.unit }}</div>
        <div class="date">{{ formatDate(item.collectionTime) }}</div>
        <div class="time">{{ formatTime(item.collectionTime) }}</div>
      </div>
    </div>
  </div>
</template>

<script>
const STATUS_COLOR_MAP = {
  0: { card: 'rgba(255, 77, 79, 0.9)', ring: 'rgba(255, 255, 255, 0.9)' },
  1: { card: 'rgba(250, 173, 20, 0.9)', ring: 'rgba(255, 255, 255, 0.9)' },
  2: { card: 'rgba(82, 196, 26, 0.9)', ring: 'rgba(255, 255, 255, 0.9)' },
  3: { card: 'rgba(250, 173, 20, 0.9)', ring: 'rgba(255, 255, 255, 0.9)' },
  4: { card: 'rgba(255, 77, 79, 0.9)', ring: 'rgba(255, 255, 255, 0.9)' }
}
  ;

export default {
  name: 'SensorCards',
  props: {
    greenhouseId: {
      type: Number,
      required: true
    }
  },
  data() {
    return {
      radius: 80,
      sensorList: [],
      timer: null,
      loading: false
    }
  },
  computed: {
    circumference() {
      return 2 * Math.PI * this.radius
    }
  },
  watch: {
    greenhouseId: {
      immediate: true,
      handler(newVal) {
        if (!newVal) return
        this.fetchSensorData()
        this.restartAutoRefresh()
      }
    }
  },
  methods: {
    async fetchSensorData() {
      if (!this.greenhouseId) return

      try {
        const res = await this.$http.get('/api/sensor/latest', {
          params: { greenhouseId: this.greenhouseId }
        })

        const d = res.data.data

        this.sensorList = [
          { key: 'temperature', label: '温度', unit: '℃', ...d.temperature },
          { key: 'light', label: '光照', unit: 'lx', ...d.light },
          { key: 'co2', label: '二氧化碳', unit: 'ppm', ...d.co2 },
          { key: 'humidityAir', label: '空气湿度', unit: '%', ...d.humidityAir },
          { key: 'humiditySoil', label: '土壤湿度', unit: '%', ...d.humiditySoil },
          { key: 'oxygen', label: '氧气', unit: '%', ...d.oxygen }
        ]
      } catch (e) {
        console.error('获取传感器数据失败', e)
      }
    },

    startAutoRefresh() {
      this.timer = setInterval(() => {
        this.fetchSensorData()
      }, 3000)
    },

    stopAutoRefresh() {
      if (this.timer) {
        clearInterval(this.timer)
        this.timer = null
      }
    },

    restartAutoRefresh() {
      this.stopAutoRefresh()
      this.startAutoRefresh()
    },

    getCardColor(status) {
      return STATUS_COLOR_MAP[status]?.card
    },
    getRingColor(status) {
      return STATUS_COLOR_MAP[status]?.ring || 'rgba(255, 255, 255, 0.5)' // 增加默认颜色兜底
    },
    getNumber(val) {
      if (val === null || val === undefined) return 0
      const num = parseFloat(String(val).replace(/[^\d.-]/g, ''))
      return isNaN(num) ? 0 : num
    },
    getPercent(item) {
      const raw = this.getNumber(item?.data)
      // 若后端返回 0~1 的小数，也兼容转为百分比
      const percent = raw <= 1 ? raw * 100 : raw
      return Math.min(Math.max(percent, 0), 100)
    },
    isPercentCard(item) {
      return item?.unit === '%'
    },
    getRingStyle(item) {
      const c = this.circumference
      if (this.isPercentCard(item)) {
        const percent = this.getPercent(item)
        return {
          stroke: this.getRingColor(item.status),
          strokeDasharray: `${c} ${c}`,
          strokeDashoffset: c - (percent / 100) * c
        }
      }
      // 非百分比卡片：隐藏高亮前景环，仅显示淡白色背景环
      return {
        stroke: 'transparent',
        strokeDasharray: `${c} ${c}`,
        strokeDashoffset: c
      }
    },
    formatDate(datetime) {
      return datetime?.split(' ')[0] || '--'
    },
    formatTime(datetime) {
      return datetime?.split(' ')[1] || '--'
    }
  },
  beforeUnmount() {
    this.stopAutoRefresh()
  }
};
</script>

<style scoped>
/* 固定两行三列布局 */
.sensor-grid {
  display: grid;
  grid-template-columns: repeat(3, 220px);
  grid-template-rows: repeat(2, 220px);
  gap: 24px;
}

.percentage-card {
  width: 100%;
  height: 100%;
  border-radius: 16px;
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1), 0 2px 4px -1px rgba(0, 0, 0, 0.06);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  position: relative;
  padding: 0;
  box-sizing: border-box;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  border: 1px solid rgba(255, 255, 255, 0.1);
  overflow: hidden; /* 防止内容溢出 */
}

.percentage-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 10px 15px -3px rgba(0, 0, 0, 0.15), 0 4px 6px -2px rgba(0, 0, 0, 0.1);
}

.progress-ring {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
}

.progress-ring-bg {
  fill: none;
  stroke: rgba(255, 255, 255, 0.2);
  stroke-width: 12;
}

.progress-ring-fill {
  fill: none;
  stroke-width: 12;
  stroke-linecap: round;
  transition: stroke-dashoffset 0.5s ease; 
}

.card-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  z-index: 1;
  position: relative;
}

.percentage-value {
  font-size: 36px;
  font-weight: 800;
  color: white;
  text-shadow: 0 2px 4px rgba(0,0,0,0.1);
  margin: 5px 0;
}

.gas-type {
  font-size: 16px;
  font-weight: 500;
  color: rgba(255, 255, 255, 0.95);
  letter-spacing: 1px;
}

.date,
.time {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.8);
  margin-top: 2px;
}
</style>
