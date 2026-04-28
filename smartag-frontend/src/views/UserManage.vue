<template>
    <div class="user-manage-container">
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
                <span class="current-module">用户管理</span>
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
            <el-card>
                <h2>员工管理</h2>

                <!-- 查询条件 -->
                <el-form :inline="true" :model="query" class="query-form">
                    <el-form-item label="用户ID">
                        <el-input v-model="query.userId" placeholder="模糊查询" />
                    </el-form-item>

                    <el-form-item label="用户名">
                        <el-input v-model="query.userName" placeholder="模糊查询" />
                    </el-form-item>

                    <el-form-item label="级别">
                        <el-select v-model="query.userLevel" placeholder="全部" clearable>
                            <el-option label="超级管理员" :value="1" />
                            <el-option label="管理员" :value="2" />
                            <el-option label="普通用户" :value="3" />
                        </el-select>
                    </el-form-item>

                    <el-form-item>
                        <el-button type="primary" @click="loadData">查询</el-button>
                        <el-button @click="resetQuery">重置</el-button>
                        <el-button type="success" @click="openAdd">新增用户</el-button>
                    </el-form-item>

                </el-form>

                <!-- 用户表格 -->
                <el-table :data="tableData" border>
                    <el-table-column prop="userId" label="用户ID" width="180" />
                    <el-table-column prop="userName" label="用户名" />
                    <el-table-column prop="userLevel" label="级别">
                        <template #default="scope">
                            {{ userLevelMap[scope.row.userLevel] || '未知' }}

                        </template>
                    </el-table-column>
                    <el-table-column label="操作" width="180">
                        <template #default="scope">
                            <el-button size="small" @click="openEdit(scope.row)">
                                编辑
                            </el-button>
                            <el-popconfirm title="确定删除该用户吗？" @confirm="handleDelete(scope.row)">
                                <template #reference>
                                    <el-button size="small" type="danger">
                                        删除
                                    </el-button>
                                </template>
                            </el-popconfirm>
                        </template>
                    </el-table-column>
                </el-table>

                <!-- 分页 -->
                <el-pagination class="pagination" layout="total, prev, pager, next" :total="total"
                    :page-size="query.pageSize" v-model:current-page="query.page" @current-change="loadData" />
            </el-card>

            <!-- 编辑弹窗 -->
            <el-dialog title="修改用户信息" v-model="editVisible" width="400px">
                <el-form :model="editForm" label-width="80px">
                    <el-form-item label="用户ID">
                        <el-input v-model="editForm.userId" disabled />
                    </el-form-item>

                    <el-form-item label="用户名">
                        <el-input v-model="editForm.userName" />
                    </el-form-item>

                    <el-form-item label="密码">
                        <el-input v-model="editForm.userPassword" type="password" />
                    </el-form-item>

                    <el-form-item label="级别">
                        <el-select v-model="editForm.userLevel">
                            <el-option label="超级管理员" :value="1" />
                            <el-option label="管理员" :value="2" />
                            <el-option label="普通用户" :value="3" />
                        </el-select>
                    </el-form-item>
                </el-form>

                <template #footer>
                    <el-button @click="editVisible = false">取消</el-button>
                    <el-button type="primary" @click="submitEdit">保存</el-button>
                </template>
            </el-dialog>
            <!-- 新增用户弹窗 -->
            <el-dialog title="新增用户" v-model="addVisible" width="400px">
                <el-form :model="addForm" label-width="80px">
                    <el-form-item label="用户ID">
                        <el-input v-model="addForm.userId" />
                    </el-form-item>

                    <el-form-item label="用户名">
                        <el-input v-model="addForm.userName" />
                    </el-form-item>

                    <el-form-item label="密码">
                        <el-input v-model="addForm.userPassword" type="password" />
                    </el-form-item>

                    <el-form-item label="级别">
                        <el-select v-model="addForm.userLevel">
                            <el-option label="超级管理员" :value="1" />
                            <el-option label="管理员" :value="2" />
                            <el-option label="普通用户" :value="3" />
                        </el-select>
                    </el-form-item>
                </el-form>

                <template #footer>
                    <el-button @click="addVisible = false">取消</el-button>
                    <el-button type="primary" @click="submitAdd">创建</el-button>
                </template>
            </el-dialog>
        </div>
    </div>
</template>


<script>
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, SwitchButton } from '@element-plus/icons-vue'

export default {
    name: 'UserManage',
    components: {
        ArrowLeft,
        SwitchButton
    },
    data() {
        return {
            query: {
                userId: '',
                userName: '',
                userLevel: null,
                page: 1,
                pageSize: 10
            },
            tableData: [],
            total: 0,
            editVisible: false,
            editForm: {},

            userLevelMap: {
                1: '超级管理员',
                2: '管理员',
                3: '普通用户'
            },
            addVisible: false,
            addForm: {
                userId: '',
                userName: '',
                userPassword: '',
                userLevel: 3
            },
            userName: '',
            userInfo: null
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
        async loadData() {
            const res = await this.$http.post(
                'http://localhost:8080/api/user/page',
                this.query
            )
            if (res.data.code === 1) {
                this.tableData = res.data.data.records
                this.total = res.data.data.total
            } else {
                ElMessage.error(res.data.msg)
            }
        },

        resetQuery() {
            this.query = {
                userId: '',
                userName: '',
                userLevel: null,
                page: 1,
                pageSize: 10
            }
            this.loadData()
        },

        openEdit(row) {
            this.editForm = { ...row }
            this.editForm.userPassword = ''
            this.editVisible = true
        },

        async submitEdit() {
            const res = await this.$http.put(
                'http://localhost:8080/api/user/update',
                this.editForm
            )
            if (res.data.code === 1) {
                ElMessage.success('修改成功')
                this.editVisible = false
                this.loadData()
            } else {
                ElMessage.error(res.data.msg)
            }
        },
        openAdd() {
            this.addForm = {
                userId: '',
                userName: '',
                userPassword: '',
                userLevel: 3
            }
            this.addVisible = true
        }
        ,
        async submitAdd() {
            const res = await this.$http.post(
                'http://localhost:8080/api/user/Register',
                this.addForm
            )

            if (res.data.code === 1) {
                ElMessage.success('用户创建成功')
                this.addVisible = false
                this.loadData()
            } else {
                ElMessage.error(res.data.msg)
            }
        },
        async handleDelete(row) {
            try {
                const res = await this.$http.delete('http://localhost:8080/api/user/delete', {
                    params: { userId: row.userId }
                })
                if (res.data.code === 1) {
                    ElMessage.success('删除成功')
                    this.loadData()
                } else {
                    ElMessage.error(res.data.msg)
                }
            } catch (e) {
                ElMessage.error('删除失败')
            }
        }

    },
    mounted() {
        this.loadUserInfo()
        this.loadData()
    }
}
</script>


<style scoped>
.user-manage-container {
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
  flex-shrink: 0;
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

/* 主体内容美化 */
.main-content {
    padding: 30px;
    flex: 1;
    overflow-y: auto;
    max-width: 1400px;
    margin: 0 auto;
    width: 100%;
    box-sizing: border-box;
}

/* 卡片玻璃拟态 */
.main-content .el-card {
    border-radius: 16px;
    border: 1px solid rgba(255, 255, 255, 0.6);
    background: rgba(255, 255, 255, 0.9);
    backdrop-filter: blur(12px);
    box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
    padding: 20px;
}

h2 {
    color: #2c3e50;
    margin-bottom: 24px;
    font-size: 22px;
    font-weight: 700;
    border-left: 4px solid #409eff;
    padding-left: 12px;
}

.query-form {
    margin-bottom: 24px;
    background: rgba(255,255,255,0.5);
    padding: 20px;
    border-radius: 12px;
}

.pagination {
    margin-top: 24px;
    text-align: right;
    padding: 10px 0;
}
</style>
