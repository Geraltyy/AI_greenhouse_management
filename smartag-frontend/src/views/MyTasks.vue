<template>
    <div class="task-page-container">
        <div class="header">
            <el-button @click="$router.push('/smartag')" link class="nav-btn">
                <el-icon class="back-icon"><ArrowLeft /></el-icon>
                返回首页
            </el-button>
            <span class="separator">/</span>
            <span class="page-title">我的任务</span>
        </div>

        <div class="content">
            <el-card class="task-card">
                <el-table :data="tasks" stripe style="width: 100%">
                    <el-table-column prop="operationName" label="任务名称" />
                    <el-table-column prop="greenhouseName" label="所属大棚" />
                    <el-table-column prop="assignerName" label="指派人" />
                    <el-table-column prop="deadline" label="截止日期">
                        <template #default="scope">
                            <span :class="{ 'overdue': isOverdue(scope.row.deadline) }">
                                {{ formatTime(scope.row.deadline) }}
                            </span>
                        </template>
                    </el-table-column>
                    <el-table-column label="操作" width="120">
                        <template #default="scope">
                            <el-button v-if="!scope.row.imageUrl" type="primary" size="small" @click="handleComplete(scope.row)">
                                去完成
                            </el-button>
                            <el-tag v-else type="success">已完成</el-tag>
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
    name: 'MyTasks',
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
                const res = await this.$http.get('http://localhost:8080/api/farming/my-tasks')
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
            return new Date(deadline) < new Date()
        },
        handleComplete(row) {
            // 跳转到农事管理页面，并带上参数以便自动打开填写弹窗
            this.$router.push({
                path: '/farming-management',
                query: { 
                    greenhouseId: row.greenhouseId,
                    taskId: row.id,
                    operationName: row.operationName,
                    operationDetails: row.operationDetails // 传递详细说明
                }
            })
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

