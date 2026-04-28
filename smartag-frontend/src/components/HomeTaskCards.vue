<template>
  <div class="task-card-container">
    <!-- 上半部分：指派的任务 -->
    <div class="task-box assigned-box">
      <div class="box-header">
        <div class="title-area">
          <span class="title">指派的任务</span>
          <div v-if="assignedUnfinishedCount > 0" class="badge">
            {{ assignedUnfinishedCount }}
          </div>
        </div>
        <el-icon class="arrow-icon" @click="$router.push('/assigned-tasks')"><ArrowRight /></el-icon>
      </div>
      <div class="box-content">
        <div v-if="assignedTasks.length === 0" class="empty-text">暂无指派任务</div>
        <div v-else class="task-item" v-for="task in displayAssignedTasks" :key="task.id">
          <div class="task-row">
            <span class="greenhouse-tag">{{ task.greenhouseId }}号棚</span>
            <span class="task-name">{{ task.operationName }}</span>
          </div>
          <div class="date-row">
             截止: {{ formatDate(task.deadline) }}
          </div>
        </div>
      </div>
    </div>

    <!-- 下半部分：我的任务 -->
    <div class="task-box my-task-box">
      <div class="box-header">
        <div class="title-area">
          <span class="title">我的任务</span>
          <div v-if="myUnfinishedCount > 0" class="badge">
            {{ myUnfinishedCount }}
          </div>
        </div>
        <el-icon class="arrow-icon" @click="$router.push('/my-tasks')"><ArrowRight /></el-icon>
      </div>
      <div class="box-content">
        <div v-if="myTasks.length === 0" class="empty-text">暂无待办任务</div>
        <div v-else class="task-item" v-for="task in displayMyTasks" :key="task.id">
          <div class="task-row">
            <span class="greenhouse-tag">{{ task.greenhouseId }}号棚</span>
            <span class="task-name">{{ task.operationName }}</span>
          </div>
          <div class="date-row">
             截止: {{ formatDate(task.deadline) }}
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { ArrowRight } from '@element-plus/icons-vue'

export default {
  name: 'HomeTaskCards',
  components: { ArrowRight },
  data() {
    return {
      assignedTasks: [],
      myTasks: []
    }
  },
  computed: {
    // 仅显示前2条，避免溢出
    displayAssignedTasks() {
        return this.assignedTasks.slice(0, 2)
    },
    displayMyTasks() {
        return this.myTasks.slice(0, 2)
    },
    assignedUnfinishedCount() {
        return this.assignedTasks.filter(t => !t.imageUrl).length
    },
    myUnfinishedCount() {
        return this.myTasks.filter(t => !t.imageUrl).length
    }
  },
  mounted() {
    this.fetchData()
  },
  methods: {
    async fetchData() {
        try {
            // 并行请求
            const [res1, res2] = await Promise.all([
                this.$http.get('http://localhost:8080/api/farming/assigned-tasks'),
                this.$http.get('http://localhost:8080/api/farming/my-tasks')
            ])
            if (res1.data.code === 1) this.assignedTasks = res1.data.data
            if (res2.data.code === 1) this.myTasks = res2.data.data
        } catch(e) {
            console.error('获取任务概览失败', e)
        }
    },
    formatDate(dateStr) {
        if (!dateStr) return ''
        const date = new Date(dateStr)
        return `${date.getMonth() + 1}-${date.getDate()}`
    }
  }
}
</script>

<style scoped>
.task-card-container {
  width: 360px; /* 调整宽度以填满剩余空间 */
  height: 464px; /* 与 GrowthStageCard 高度对齐 */
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.task-box {
  flex: 1;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(12px);
  border-radius: 16px;
  padding: 16px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.6);
  display: flex;
  flex-direction: column;
}

.box-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 12px;
}

.title-area {
    display: flex;
    align-items: center;
    gap: 8px;
}

.title {
    font-size: 15px;
    font-weight: 600;
    color: #2c3e50;
}

.badge {
    background: #f56c6c;
    color: #fff;
    font-size: 12px;
    height: 18px;
    min-width: 18px;
    border-radius: 9px;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 0 4px;
    font-weight: bold;
}

.arrow-icon {
    cursor: pointer;
    color: #909399;
    font-size: 14px;
}
.arrow-icon:hover { color: #409eff; }

.box-content {
    flex: 1;
    overflow: hidden;
}

.empty-text {
    font-size: 13px;
    color: #c0c4cc;
    text-align: center;
    margin-top: 20px;
}

.task-item {
    background: rgba(242, 243, 245, 0.5);
    border-radius: 8px;
    padding: 8px;
    margin-bottom: 8px;
}

.task-row {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 4px;
}

.greenhouse-tag {
    font-size: 12px;
    background: #e1f3d8;
    color: #67c23a;
    padding: 2px 6px;
    border-radius: 4px;
}

.task-name {
    font-size: 13px;
    color: #606266;
    font-weight: 500;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    max-width: 80px;
}

.date-row {
    font-size: 12px;
    color: #909399;
    text-align: right;
}
</style>

