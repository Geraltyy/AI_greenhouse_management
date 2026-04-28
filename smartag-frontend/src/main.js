import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import ElementPlus from 'element-plus'
import axios from 'axios'
import 'element-plus/dist/index.css'

const app = createApp(App)

// axios
const http = axios.create({
  baseURL: 'http://localhost:8080',
  timeout: 10000
})

// 请求拦截器 - 自动添加token
http.interceptors.request.use(
  config => {
    const token = localStorage.getItem('token')
    console.log('请求拦截器 - token:', token) // 添加调试日志
    if (token) {
      config.headers.token = `${token}`
      console.log('已添加Token头:', config.headers.token) // 调试日志
    }
    return config
  },
  error => {
    return Promise.reject(error)
  }
)

// 响应拦截器 - 统一处理错误
http.interceptors.response.use(
  response => {
    return response
  },
  error => {
    if (error.response?.status === 401) {
      // token过期或无效
      localStorage.removeItem('token')
      localStorage.removeItem('userInfo')
      router.push('/login')
    }
    return Promise.reject(error)
  }
)

// 全局挂载
app.config.globalProperties.$http = http

window.addEventListener('auth-expired', () => {
  router.replace('/login')
})

app.use(router)
app.use(ElementPlus)
app.mount('#app')
