<template>
    <div id="login-app">
        <div class="login-container">
            <!-- 登录表单卡片 -->
            <div class="login-card">
                <div class="login-header">
                    <h1>智能农业果蔬系统</h1>
                    <p>欢迎回来，请登录您的账户</p>
                </div>

                <el-form :model="loginForm" :rules="loginRules" ref="loginFormRef" class="login-form"
                    @submit.prevent="handleLogin">
                    <!-- 用户ID输入 -->
                    <el-form-item prop="userId">
                        <el-input v-model="loginForm.userId" placeholder="请输入用户ID" size="large"
                            prefix-icon="el-icon-user" clearable>
                        </el-input>
                    </el-form-item>

                    <!-- 密码输入 -->
                    <el-form-item prop="password">
                        <el-input v-model="loginForm.password" type="password" placeholder="请输入密码" size="large"
                            prefix-icon="el-icon-lock" show-password clearable @keyup.enter="handleLogin">
                        </el-input>
                    </el-form-item>

                    <!-- 登录按钮 -->
                    <el-form-item>
                        <el-button type="primary" size="large" :loading="loading" @click="handleLogin"
                            class="login-button">
                            {{ loading ? '登录中...' : '登录' }}
                        </el-button>
                    </el-form-item>
                </el-form>
            </div>
        </div>
    </div>
</template>

<script>
import { ElMessage } from 'element-plus'

export default {
    name: 'LoginPage',
    data() {
        return {
            loading: false,
            loginForm: {
                userId: '',
                password: ''
            },
            loginRules: {
                userId: [
                    { required: true, message: '请输入用户ID', trigger: 'blur' },
                    { min: 1, message: '用户ID不能为空', trigger: 'blur' }
                ],
                password: [
                    { required: true, message: '请输入密码', trigger: 'blur' },
                    { min: 1, message: '密码不能为空', trigger: 'blur' }
                ]
            }
        }
    },
    methods: {
        async handleLogin() {
            // 表单验证
            this.$refs.loginFormRef.validate(async (valid) => {
                if (!valid) {
                    return
                }

                this.loading = true

                try {
                    // 调用后端登录API
                    const response = await this.$http.post('http://localhost:8080/api/user/login', {
                        userId: this.loginForm.userId,
                        password: this.loginForm.password
                    })

                    // 根据你的接口响应格式处理
                    if (response.data.code === 1) {
                        ElMessage.success('登录成功')

                        // 保存用户信息和token
                        const userData = response.data.data
                        localStorage.setItem('token', userData.token)
                        localStorage.setItem('userInfo', JSON.stringify({
                            userId: userData.userId,
                            userName: userData.userName,
                            userLevel: userData.userLevel
                        }))

                        console.log('登录成功，用户信息:', userData)

                        // 跳转到主页
                        this.$router.push('/SmartAG')
                    } else {
                        // 如果code不是1，显示错误消息
                        ElMessage.error(response.data.msg || '登录失败')
                    }
                } catch (error) {
                    console.error('登录错误:', error)
                    this.handleLoginError(error)
                } finally {
                    this.loading = false
                }
            })
        },

        handleLoginError(error) {
            if (error.response) {
                // 后端返回的错误
                const errorData = error.response.data
                if (errorData.msg) {
                    ElMessage.error(errorData.msg)
                } else {
                    ElMessage.error(`登录失败: ${error.response.status}`)
                }
            } else if (error.request) {
                // 网络错误
                ElMessage.error('网络错误，请检查：\n1. 后端服务是否启动\n2. 地址是否为 http://localhost:8080\n3. 网络连接是否正常')
                console.error('网络请求失败:', error.request)
            } else {
                // 其他错误
                ElMessage.error('登录失败，请重试')
                console.error('登录错误:', error.message)
            }
        },

    },

    mounted() {
        // 页面加载时检查是否已登录
        const token = localStorage.getItem('token')
        if (token) {
            console.log('检测到已登录，自动跳转到主页')
            this.$router.push('/SmartAG')
        }
    }
}
</script>

<style scoped>
#login-app {
    height: 100vh;
    display: flex;
    align-items: center;
    justify-content: center;
    background-image: url('@/assets/images/login-bg.jpg');
    /* 背景图片路径 */
    background-size: cover;
    background-position: center;
    background-repeat: no-repeat;
}

.login-container {
    height: 100vh;
    width: 100vw;
    background-image: url('../assets/img/greenhouse.webp');/* 使用webp文件 */
    background-size: cover;
    background-position: center;
    background-repeat: no-repeat;
    background-attachment: fixed;/* 固定背景 */
    display: flex;
    align-items: center;
    justify-content: center;
}

.login-card {
    width: 450px;
    background: rgba(255, 255, 255, 0.95);
    border-radius: 12px;
    padding: 50px 45px;
    box-shadow: 0 8px 32px rgba(0, 0, 0, 0.1);
    backdrop-filter: blur(10px);
    border: 1px solid rgba(255, 255, 255, 0.2);
    box-sizing: border-box;
}

.login-header {
    text-align: center;
    margin-bottom: 30px;
}

.login-header h1 {
    color: #2c3e50;
    margin-bottom: 8px;
    font-size: 28px;
    font-weight: 600;
}

.login-header p {
    color: #7f8c8d;
    margin: 0;
    font-size: 14px;
}

.login-form {
    width: 100%;
}

.login-button {
    width: 100%;
    height: 45px;
    font-size: 16px;
    margin-top: 10px;
}


/* 响应式设计 */
@media (max-width: 480px) {
    .login-container {
        padding: 15px;
    }

    .login-card {
        padding: 30px 20px;
    }

    .login-header h1 {
        font-size: 24px;
    }
}
</style>