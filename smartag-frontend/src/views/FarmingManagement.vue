<template>
  <div class="farming-manage-container">
    <!-- 顶部导航栏 -->
    <div class="header">
      <div class="header-left">
        <el-button @click="$router.push('/smartag')" link class="nav-btn">
          <el-icon class="back-icon">
            <ArrowLeft />
          </el-icon>
          返回首页
        </el-button>
        <span class="separator">/</span>
        <span class="current-module">农事管理</span>

        <div class="greenhouse-selector">
          <el-select v-model="selectedGreenhouseId" placeholder="选择大棚" size="large" style="width: 200px"
                     @change="handleGreenhouseChange">
            <el-option v-for="item in greenhouseList" :key="item.greenhouseId" :label="item.greenhouseName"
                       :value="item.greenhouseId" />
          </el-select>
          <span class="current-greenhouse-label" v-if="selectedGreenhouseId">
                        当前大棚：{{ currentGreenhouseName }}
                    </span>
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

    <div class="main-content">
      <el-card class="box-card">
        <FarmingOperationCard
            v-if="selectedGreenhouseId"
            ref="farmingCard"
            :greenhouse-id="selectedGreenhouseId"
            :user-info="userInfo"
            class="farming-card-full"
        />
        <div v-else class="empty-state">
          请先选择大棚以查看农事记录
        </div>
      </el-card>
    </div>
  </div>
</template>

<script>
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, SwitchButton } from '@element-plus/icons-vue'
import FarmingOperationCard from '@/components/FarmingOperationCard.vue'

export default {
  name: 'FarmingManagement',
  components: {
    ArrowLeft,
    SwitchButton,
    FarmingOperationCard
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
        this.$router.replace('/login')
      } catch (_) { }
    },
    async fetchGreenhouseList() {
      try {
        const res = await this.$http.get(
            'http://localhost:8080/api/greenhouse/all'
        )
        if (res.data.code === 1) {
          this.greenhouseList = res.data.data
          if (this.greenhouseList.length > 0) {
            // 默认选择第一个，或者可以从路由参数/本地存储读取上一次的选择
            this.selectedGreenhouseId = this.greenhouseList[0].greenhouseId
          }
        } else {
          ElMessage.error(res.data.msg || '获取大棚列表失败')
        }
      } catch (e) {
        ElMessage.error('无法获取大棚列表')
      }
    },
    handleGreenhouseChange() {
      // 可以添加额外逻辑
    }
  },
  mounted() {
    this.loadUserInfo()
    this.fetchGreenhouseList().then(() => {
      // 检查URL参数是否有 taskId，如果有则自动打开弹窗
      const { taskId, operationName, greenhouseId, operationDetails } = this.$route.query
      if (taskId && greenhouseId) {
        // 等待子组件加载
        this.$nextTick(() => {
          // 实际上这里的 FarmingOperationCard 是根据 v-if="selectedGreenhouseId" 渲染的
          // fetchGreenhouseList 会设置 selectedGreenhouseId
          // 如果 URL 传了 greenhouseId，优先使用它
          this.selectedGreenhouseId = parseInt(greenhouseId)
          // 然后调用子组件方法
          setTimeout(() => {
            const card = this.$refs.farmingCard
            if (card) {
              card.openComplete(taskId, operationName, operationDetails)
            }
          }, 500)
        })
      }
    })
  }
}
</script>

<style scoped>
.farming-manage-container {
  min-height: 100vh;
  background-image: url('../assets/img/greenhouse.webp');
  background-size: cover;
  background-position: center;
  background-repeat: no-repeat;
  background-attachment: fixed;
  display: flex;
  flex-direction: column;
  background-color: #f5f7fa;
}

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
  flex-shrink: 0;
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

.greenhouse-selector {
  margin-left: 20px;
  display: flex;
  align-items: center;
  gap: 10px;
  background: rgba(0,0,0,0.02);
  padding: 4px 10px;
  border-radius: 8px;
}

.current-greenhouse-label {
  font-size: 14px;
  color: #606266;
  font-weight: 500;
}

.welcome-text {
  color: #606266;
  font-size: 14px;
}

.main-content {
  padding: 10px;
  flex: 1;
  overflow-y: auto;
  max-width: 1600px;
  margin: 0 auto;      /* 水平居中 */
  width: 100%;
  box-sizing: border-box;
}

.box-card {
  border-radius: 16px !important;
  border: 1px solid rgba(255, 255, 255, 0.6) !important;
  background: rgba(255, 255, 255, 0.9) !important;
  backdrop-filter: blur(12px);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1) !important;
  padding: 5px;
}

.content-wrapper {
  width: 100%;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(12px);
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.6);
}

.empty-state {
  text-align: center;
  padding: 40px;
  color: #909399;
  font-size: 16px;
}

/* 覆盖 FarmingOperationCard 的一些样式以适应全页显示 */
:deep(.el-card) {
  border: none;
  box-shadow: none;
  background: transparent;
}
</style>

