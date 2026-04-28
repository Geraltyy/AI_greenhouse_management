<template>
    <div class="task-page-container">
        <div class="header">
            <el-button @click="$router.push('/smartag')" link class="nav-btn">
                <el-icon class="back-icon"><ArrowLeft /></el-icon>
                返回首页
            </el-button>
            <span class="separator">/</span>
            <span class="page-title">我指派的任务</span>
        </div>

        <div class="content">
            <el-card class="task-card">
                <el-table :data="tasks" stripe style="width: 100%">
                    <el-table-column prop="operationName" label="任务名称" />
                    <el-table-column prop="greenhouseName" label="所属大棚" />
                    <el-table-column prop="userName" label="被指派人" />
                    <el-table-column prop="deadline" label="截止日期">
                        <template #default="scope">
                            <span :class="{ 'overdue': isOverdue(scope.row.deadline) }">
                                {{ formatTime(scope.row.deadline) }}
                            </span>
                        </template>
                    </el-table-column>
                    <el-table-column label="状态" width="120">
                        <template #default="scope">
                            <el-tag :type="getStatusType(scope.row)">
                                {{ getStatusText(scope.row) }}
                            </el-tag>
                        </template>
                    </el-table-column>
                </el-table>
            </el-card>
        </div>
    </div>
</template>

<script>
import { ArrowLeft } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

export default {
    name: 'AssignedTasks',
    components: { ArrowLeft },
    data() {
        return {
            tasks: []
        }
    },
    created() {
        this.fetchTasks()
    },
    methods: {
        async fetchTasks() {
            try {
                const res = await this.$http.get('http://localhost:8080/api/farming/assigned-tasks')
                if (res.data.code === 1) {
                    this.tasks = res.data.data
                }
            } catch (e) {
                ElMessage.error('获取任务列表失败')
            }
        },
        formatTime(time) {
            return time ? time.replace('T', ' ') : ''
        },
        isOverdue(deadline) {
            return new Date(deadline) < new Date() && !this.isCompleted
        },
        getStatusType(row) {
             // 简单的逻辑：有图片视为已完成（暂时逻辑，可优化）
            return row.imageUrl ? 'success' : (this.isOverdue(row.deadline) ? 'danger' : 'warning')
        },
        getStatusText(row) {
            return row.imageUrl ? '已完成' : (this.isOverdue(row.deadline) ? '已逾期' : '进行中')
        }
    }
}
</script>

<style scoped>
.task-page-container {
    height: 100vh;
    background-color: #f5f7fa;
    display: flex;
    flex-direction: column;
}
.header {
    background: #fff;
    padding: 16px 40px;
    display: flex;
    align-items: center;
    box-shadow: 0 2px 8px rgba(0,0,0,0.05);
}
.separator { margin: 0 10px; color: #ccc; }
.page-title { font-weight: bold; font-size: 16px; color: #303133; }
.content { padding: 20px; max-width: 1200px; margin: 0 auto; width: 100%; }
.overdue { color: #f56c6c; font-weight: bold; }
</style>

