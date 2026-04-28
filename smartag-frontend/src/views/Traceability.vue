<template>
  <div class="traceability-container">
    <div class="header">
      <div class="header-left">
        <el-button @click="$router.push('/smartag')" link class="nav-btn">
          <el-icon class="back-icon">
            <ArrowLeft />
          </el-icon>
          返回首页
        </el-button>
        <span class="separator">/</span>
        <span class="current-module">绿色溯源系统</span>
      </div>

      <div class="header-right">
        <span class="welcome-text">欢迎，{{ userName }}</span>
        <el-button size="small" type="primary" @click="handleLogout">
          退出登录
        </el-button>
      </div>
    </div>

    <div class="main-content">
      <el-card class="box-card">
        <div class="search-section">
          <el-input v-model="batchIdInput" placeholder="请输入果蔬批次号" style="width: 300px; margin-right: 15px;" clearable />
          <el-button type="primary" @click="handleQuery">查询溯源信息</el-button>
        </div>

        <div v-if="traceData" class="result-content">
          <!-- 基础信息 -->
          <el-card class="info-card" shadow="never">
            <el-descriptions title="批次基础信息" :column="4" border>
              <el-descriptions-item label="果蔬名称">{{ traceData.cropName }}</el-descriptions-item>
              <el-descriptions-item label="批次编号">{{ traceData.batchId }}</el-descriptions-item>
              <el-descriptions-item label="种植日期">{{ formatDate(traceData.plantingDate) }}</el-descriptions-item>
              <el-descriptions-item label="收获日期">{{ formatDate(traceData.harvestDate) || '种植中' }}</el-descriptions-item>
            </el-descriptions>
          </el-card>

          <!-- 总平均值 -->
          <h3 class="section-title">生长周期环境数据总览（平均值）</h3>
          <div class="average-grid">
            <div v-for="sensor in sensors" :key="sensor.key" class="data-card">
              <div class="data-label">{{ sensor.label }}</div>
              <div class="data-value">
                {{ formatNumber(traceData.overallAverages[sensor.key]) }}
                <span class="unit">{{ sensor.unit }}</span>
              </div>
            </div>
          </div>

          <!-- 每周趋势图 -->
          <h3 class="section-title">生长周期环境数据周趋势</h3>
          <div class="charts-grid">
            <div v-for="sensor in sensors" :key="sensor.key" class="chart-box">
              <div class="chart-title">{{ sensor.label }}周平均变化</div>
              <div :ref="el => setChartRef(el, sensor.key)" class="chart-div"></div>
            </div>
          </div>

          <!-- 农事记录 -->
          <h3 class="section-title">全周期农事操作记录</h3>
          <div class="timeline-container">
            <el-timeline>
              <el-timeline-item v-for="(op, index) in traceData.farmingOperations" :key="index"
                :timestamp="formatDateTime(op.operationTime)" placement="top" type="primary">
                <el-card class="operation-card">
                  <div class="op-header">
                    <span class="op-name">{{ op.operationName }}</span>
                    <span class="op-user">操作员: {{ op.userName }}</span>
                  </div>
                  <div class="op-content">{{ op.operationDetails || '无详细描述' }}</div>
                  <div v-if="op.imageUrl" class="op-image">
                    <img :src="getImageUrl(op.imageUrl)" alt="操作图片" />
                  </div>
                </el-card>
              </el-timeline-item>
            </el-timeline>
          </div>
        </div>

        <el-empty v-else description="请输入批次号查询溯源信息" style="margin-top: 50px;"></el-empty>
      </el-card>
    </div>
  </div>
</template>

<script>
import * as echarts from 'echarts'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'

export default {
  name: 'Traceability',
  components: {
    ArrowLeft
  },
  data() {
    return {
      batchIdInput: '',
      traceData: null,
      chartRefs: {},
      charts: {},
      sensors: [
        { key: 'temperature', label: '温度', unit: '℃' },
        { key: 'light', label: '光照', unit: 'lx' },
        { key: 'humidityAir', label: '空气湿度', unit: '%' },
        { key: 'humiditySoil', label: '土壤湿度', unit: '%' },
        { key: 'oxygen', label: '氧气', unit: '%' },
        { key: 'co2', label: '二氧化碳', unit: 'ppm' }
      ],
      userName: '',
      userInfo: null
    }
  },
  methods: {
    handleResize() {
      Object.values(this.charts).forEach(chart => {
        chart && chart.resize()
      })
    },
    async handleQuery() {
      if (!this.batchIdInput) {
        ElMessage.warning('请输入批次号')
        return
      }
      try {
        const res = await this.$http.get(`/api/traceability/${this.batchIdInput}`)
        if (res.data.code === 1) {
          this.traceData = res.data.data
          this.$nextTick(() => {
            this.renderCharts()
          })
        } else {
          ElMessage.error(res.data.msg || '查询失败')
          this.traceData = null
        }
      } catch (e) {
        console.error(e)
        ElMessage.error('查询出错')
      }
    },
    setChartRef(el, key) {
      if (el) {
        this.chartRefs[key] = el
      }
    },
    renderCharts() {
      if (!this.traceData || !this.traceData.weeklyCharts) return

      this.sensors.forEach(sensor => {
        const dataList = this.traceData.weeklyCharts[sensor.key] || []
        const container = this.chartRefs[sensor.key]
        if (!container) return

        let chart = this.charts[sensor.key]
        if (!chart) {
          chart = echarts.init(container)
          this.charts[sensor.key] = chart
        }

        const weeks = dataList.map(item => item.week)
        const values = dataList.map(item => item.value)

        const option = {
          tooltip: {
            trigger: 'axis'
          },
          grid: {
            left: '10%',
            right: '5%',
            bottom: '10%',
            top: '10%'
          },
          xAxis: {
            type: 'category',
            data: weeks,
            axisLabel: {
              rotate: 30, // 避免标签重叠
              interval: 0
            }
          },
          yAxis: {
            type: 'value',
            name: sensor.unit
          },
          series: [
            {
              data: values,
              type: 'line',
              smooth: true,
              name: sensor.label,
              itemStyle: {
                color: '#409EFF'
              },
              areaStyle: {
                color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                  { offset: 0, color: 'rgba(64,158,255,0.5)' },
                  { offset: 1, color: 'rgba(64,158,255,0.1)' }
                ])
              }
            }
          ]
        }
        chart.setOption(option)
      })
    },
    formatDate(dateStr) {
      if (!dateStr) return ''
      const date = new Date(dateStr)
      const year = date.getFullYear()
      const month = String(date.getMonth() + 1).padStart(2, '0')
      const day = String(date.getDate()).padStart(2, '0')
      return `${year}-${month}-${day}`
    },
    formatDateTime(dateStr) {
      if (!dateStr) return ''
      const date = new Date(dateStr)
      const year = date.getFullYear()
      const month = String(date.getMonth() + 1).padStart(2, '0')
      const day = String(date.getDate()).padStart(2, '0')
      const hours = String(date.getHours()).padStart(2, '0')
      const minutes = String(date.getMinutes()).padStart(2, '0')
      const seconds = String(date.getSeconds()).padStart(2, '0')
      return `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`
    },
    formatNumber(num) {
      return num !== undefined && num !== null ? Number(num).toFixed(2) : '--'
    },
    getImageUrl(path) {
        if (!path) return ''
        if (path.startsWith('http')) return path
        return 'http://localhost:8080' + path
    },
    getSensorLabel(key) {
      const s = this.sensors.find(item => item.key === key)
      return s ? s.label : key
    },
    getSensorUnit(key) {
      const s = this.sensors.find(item => item.key === key)
      return s ? s.unit : ''
    },
    loadUserInfo() {
      const info = localStorage.getItem('userInfo')
      if (info) {
        this.userInfo = JSON.parse(info)
        this.userName = this.userInfo.userName || this.userInfo.userId || '用户'
      }
    },
    async handleLogout() {
      try {
        await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        })
        localStorage.clear()
        this.$router.push('/')
      } catch (_) { }
    }
  },
  mounted() {
    this.loadUserInfo()
    window.addEventListener('resize', this.handleResize)
  },
  beforeUnmount() {
    window.removeEventListener('resize', this.handleResize)
    Object.values(this.charts).forEach(c => c.dispose())
  }
}
</script>

<style scoped>
.traceability-container {
  height: 100vh;
  background-image: url('../assets/img/greenhouse.webp');
  background-size: cover;
  background-position: center;
  background-repeat: no-repeat;
  background-attachment: fixed;
  display: flex;
  flex-direction: column;
  background-color: #f5f7fa;
}

/* 顶部导航栏复用 SmartAG 高级样式 */
.header {
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(16px);
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 40px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.5);
  position: sticky;
  top: 0;
  z-index: 100;
  transition: all 0.3s ease;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.nav-btn {
  font-size: 15px !important;
  font-weight: 500 !important;
  color: #606266 !important;
  padding: 8px 20px !important;
  border-radius: 20px !important;
  transition: all 0.3s !important;
  background: transparent;
}

.nav-btn:hover {
  color: #409eff !important;
  background: rgba(64, 158, 255, 0.1) !important;
}

.back-icon {
  margin-right: 6px;
  font-size: 18px;
}

.separator {
  color: #c0c4cc;
  font-size: 16px;
}

.current-module {
  font-size: 16px;
  font-weight: 600;
  color: #409eff;
  background: rgba(64, 158, 255, 0.1);
  padding: 6px 16px;
  border-radius: 20px;
  border: 1px solid rgba(64, 158, 255, 0.2);
}

.welcome-text {
  color: #606266;
  font-size: 14px;
}

/* 内容区域高级化 */
.main-content {
  padding: 30px;
  flex: 1;
  overflow-y: auto;
  max-width: 1400px;
  margin: 0 auto;
  width: 100%;
  box-sizing: border-box;
}

/* 主卡片玻璃拟态 */
.box-card {
  border-radius: 16px !important;
  border: 1px solid rgba(255, 255, 255, 0.6) !important;
  background: rgba(255, 255, 255, 0.9) !important;
  backdrop-filter: blur(12px);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1) !important;
  padding: 20px;
}

.search-section {
  padding-bottom: 24px;
  margin-bottom: 24px;
  display: flex;
  justify-content: center;
  border-bottom: 1px solid rgba(0,0,0,0.06);
}

.result-content {
  display: flex;
  flex-direction: column;
  gap: 32px;
}

.info-card {
  box-shadow: none !important;
  border: 1px solid #ebeef5;
  background: transparent !important; /* 让父容器背景透出来 */
}

/* 标题样式 */
.section-title {
  border-left: 4px solid #409eff;
  padding-left: 12px;
  margin: 10px 0 20px 0;
  color: #2c3e50;
  font-size: 18px;
  font-weight: 700;
  display: flex;
  align-items: center;
}

.average-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: 20px;
}

.data-card {
  background: rgba(255,255,255,0.7);
  padding: 24px;
  border-radius: 12px;
  text-align: center;
  border: 1px solid rgba(255,255,255,0.8);
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.05);
  transition: all 0.3s ease;
}

.data-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 10px 15px -3px rgba(0, 0, 0, 0.1);
  background: #fff;
}

.data-label {
  color: #606266;
  font-size: 14px;
  margin-bottom: 8px;
  font-weight: 500;
}

.data-value {
  color: #409EFF;
  font-size: 24px;
  font-weight: 800;
}

.charts-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(350px, 1fr));
  gap: 24px;
}

.chart-box {
  background: #fff;
  padding: 20px;
  border-radius: 12px;
  border: 1px solid #f0f2f5;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.05);
  transition: transform 0.3s;
}

.chart-box:hover {
    transform: translateY(-2px);
    box-shadow: 0 8px 24px rgba(0,0,0,0.08);
}

.chart-div {
  width: 100%;
  height: 280px;
}

.timeline-container {
  background: #fff;
  padding: 40px;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(0,0,0,0.05);
}

.operation-card {
    border-radius: 8px;
    border: none;
    box-shadow: 0 2px 8px rgba(0,0,0,0.08) !important;
}

.op-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 12px;
  border-bottom: 1px solid #f0f2f5;
  padding-bottom: 8px;
}

.op-image {
  margin-top: 10px;
}

.op-image img {
  max-width: 200px;
  max-height: 200px;
  border-radius: 4px;
  border: 1px solid #eee;
  object-fit: cover;
}
</style>
