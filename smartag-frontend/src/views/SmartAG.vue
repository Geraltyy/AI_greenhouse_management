<template>
  <div class="smart-ag-container">
    <!-- 顶部导航栏 -->
    <div class="header">
      <div class="header-left">
        <el-select v-model="selectedGreenhouseId" placeholder="选择大棚" size="large" style="width: 200px"
          @change="handleGreenhouseChange">
          <el-option v-for="item in greenhouseList" :key="item.greenhouseId" :label="item.greenhouseName"
            :value="item.greenhouseId" />
        </el-select>

        <span class="current-greenhouse">
          当前大棚：{{ currentGreenhouseName }}
        </span>

        <div class="nav-links">
          <el-button link type="primary" @click="goTraceability" class="nav-btn">
            绿色溯源
          </el-button>

          <span class="separator">/</span>
          <el-button link type="primary" @click="goFarmingManagement" class="nav-btn">
            农事管理
          </el-button>

          <template v-if="userInfo && userInfo.userLevel === 1">
            <span class="separator">/</span>
            <el-button link type="primary" @click="goUserManage" class="nav-btn">
              用户管理
            </el-button>
          </template>

          <span class="separator">/</span>
          <el-button link type="success" @click="goAiAdvisor" class="nav-btn ai-btn">
            <el-icon style="margin-right: 4px"><Cpu /></el-icon>
            AI 农事顾问
          </el-button>
        </div>
      </div>

      <div class="header-right">


        <span class="welcome-text">欢迎，{{ userName }}</span>
        <el-button type="danger" plain @click="handleLogout">
          <el-icon class="el-icon--left"><SwitchButton /></el-icon>
          退出登录
        </el-button>
      </div>
    </div>

    <!-- 主体内容 -->
    <div class="main-content">
      <div class="sensor-data-container">
        <h2 class="section-title">
          传感器数据 - {{ currentGreenhouseName }}
        </h2>

        <div class="monitor-row">
          <!-- 六个传感器卡片 -->
          <SensorCards v-if="selectedGreenhouseId" :greenhouse-id="selectedGreenhouseId" ref="sensorCards" />
          
          <!-- 生长阶段卡片 -->
          <GrowthStageCard v-if="selectedGreenhouseId" :greenhouse-id="selectedGreenhouseId" />

          <!-- 任务卡片 (占据之前预留位置) -->
          <HomeTaskCards ref="taskCards" />
        </div>

        <h2 class="section-title">
          近15天平均数据
        </h2>
        <!-- 六个历史数据卡片 -->
        <SensorHistoryCharts v-if="selectedGreenhouseId" :greenhouse-id="selectedGreenhouseId" />

      </div>
    </div>
  </div>
</template>

<script>
import { ElMessage, ElMessageBox } from 'element-plus'
import SensorCards from '@/components/SensorCards.vue'
import SensorHistoryCharts from '@/components/SensorHistoryCharts.vue'
import GrowthStageCard from '@/components/GrowthStageCard.vue'
import HomeTaskCards from '@/components/HomeTaskCards.vue'
import { SwitchButton, Cpu } from '@element-plus/icons-vue'


export default {
  name: 'SmartAG',
  components: {
    SensorCards,
    SensorHistoryCharts,
    GrowthStageCard,
    HomeTaskCards,
    SwitchButton,
    Cpu
  },
  data() {
    return {
      greenhouseList: [],
      selectedGreenhouseId: null,
      userInfo: null,
      userName: ''
    }
  },
  computed: {
    currentGreenhouseName() {
      const g = this.greenhouseList.find(
        item => item.greenhouseId === this.selectedGreenhouseId
      )
      return g ? g.greenhouseName : '未选择大棚'
    }
  },
  methods: {
    async fetchGreenhouseList() {
      try {
        const res = await this.$http.get(
          'http://localhost:8080/api/greenhouse/all'
        )
        if (res.data.code === 1) {
          this.greenhouseList = res.data.data
          if (this.greenhouseList.length > 0) {
            this.selectedGreenhouseId =
              this.greenhouseList[0].greenhouseId
          }
        } else {
          ElMessage.error(res.data.msg || '获取大棚列表失败')
        }
      } catch (e) {
        if (e.response?.status !== 401) {
          ElMessage.error('无法获取大棚列表')
        }
      }
    },

    handleGreenhouseChange() {
      console.log('切换到大棚:', this.selectedGreenhouseId);
    },

    loadUserInfo() {
      const info = localStorage.getItem('userInfo')
      if (info) {
        this.userInfo = JSON.parse(info)
        this.userName =
          this.userInfo.userName || this.userInfo.userId || '用户'
      }
    },

    async handleLogout() {
      try {
        await ElMessageBox.confirm(
          '确定要退出登录吗？',
          '提示',
          {
            confirmButtonText: '确定',
            cancelButtonText: '取消',
            type: 'warning'
          }
        )
        localStorage.clear()
        this.$router.replace('/login')
      } catch (_) { }
    },
    goUserManage() {
      this.$router.push('/user-manage')
    },
    goTraceability() {
      this.$router.push('/traceability')
    },
    goFarmingManagement() {
      this.$router.push('/farming-management')
    },
    goAiAdvisor() {
      // 传递当前大棚ID
      this.$router.push({
        path: '/ai-advisor',
        query: { greenhouseId: this.selectedGreenhouseId }
      })
    }

  },
  async mounted() {
    const token = localStorage.getItem('token')
    if (!token) {
      this.$router.push('/')
      return
    }

    this.loadUserInfo()
    await this.fetchGreenhouseList()
  }
}
</script>

<style scoped>
/* 移除 placeholder-card 相关样式，或保留备用 */
.smart-ag-container {
  height: 100vh;
  background-image: url('../assets/img/greenhouse.webp');
  /* 使用webp文件 */
  background-size: cover;
  background-position: center;
  background-repeat: no-repeat;
  background-attachment: fixed;
  /* 固定背景 */
  display: flex;
  flex-direction: column;
  background-color: #f5f7fa;
}

.header {
  background: rgba(255, 255, 255, 0.95); /* 提高不透明度 */
  backdrop-filter: blur(16px);
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08); /* 更柔和的阴影 */
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 40px; /* 增加内边距 */
  border-bottom: 1px solid rgba(255, 255, 255, 0.5);
  position: sticky;
  top: 0;
  z-index: 100;
  transition: all 0.3s ease;
}

.header:hover {
  background: rgba(255, 255, 255, 1);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 32px; /* 增加间距 */
}

/* 增强下拉框样式 (需通过 :deep 或全局样式调整 Element Plus 组件，这里仅调整容器) */
.header-left .el-select {
  --el-select-input-focus-border-color: #409eff;
}

.current-greenhouse {
  font-size: 16px;
  font-weight: 600;
  color: #2c3e50;
  background: rgba(64, 158, 255, 0.1);
  padding: 6px 16px;
  border-radius: 20px;
  border: 1px solid rgba(64, 158, 255, 0.2);
}

.nav-links {
  display: flex;
  align-items: center;
  background: rgba(0,0,0,0.03);
  padding: 4px 6px;
  border-radius: 24px;
}

.separator {
  margin: 0 4px;
  color: #c0c4cc;
  font-size: 14px;
}

.nav-btn {
  font-size: 15px !important;
  font-weight: 500 !important;
  color: #606266 !important;
  padding: 6px 16px !important;
  border-radius: 18px !important;
  transition: all 0.3s !important;
}

.nav-btn:hover {
  color: #409eff !important;
  background: #fff;
  box-shadow: 0 2px 8px rgba(0,0,0,0.05);
}

.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.welcome-text {
  color: #606266;
  font-size: 14px;
}

.main-content {
  padding: 20px;
  flex: 1;
  overflow-y: auto;
}

.sensor-data-container {
  max-width: 1400px;
  margin: 0 auto;
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(12px);
  padding: 30px;
  border-radius: 16px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.6);
}

.section-title {
  text-align: left;
  color: #1f2937;
  margin-bottom: 24px;
  font-size: 22px;
  font-weight: 700;
  display: flex;
  align-items: center;
  gap: 10px;
}

.section-title::before {
  content: '';
  display: block;
  width: 4px;
  height: 24px;
  background: #409eff;
  border-radius: 2px;
}

.monitor-row {
  display: flex;
  gap: 24px;
  flex-wrap: wrap;
  align-items: flex-start;
  margin-bottom: 40px;
}

.placeholder-card {
  width: 200px; /* 与 GrowthStageCard 宽度一致 */
  height: 444px; /* GrowthStageCard 高度(220 * 2) + gap(24) = 464, 减去微调 */
  /* 计算：2个220px高的卡片 + 24px间距 = 464px。
     GrowthStageCard 内部是两个 220px 高的卡片吗？
     查看 GrowthStageCard 源码：
     .stage-card { height: 220px }
     .growth-wrapper { gap: 24px }
     所以 GrowthStageCard 总高度 = 220 + 220 + 24 = 464px。
     这里设置占位卡片高度为 464px。
  */
  height: 464px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.4);
  border: 2px dashed rgba(64, 158, 255, 0.3);
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s;
  backdrop-filter: blur(4px);
}

.placeholder-card:hover {
  background: rgba(255, 255, 255, 0.6);
  border-color: #409eff;
  transform: translateY(-2px);
  box-shadow: 0 8px 16px rgba(0,0,0,0.05);
}

.placeholder-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  color: #909399;
  font-weight: 500;
}
</style>
