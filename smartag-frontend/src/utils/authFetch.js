const BASE_URL = 'http://localhost:8080'

export async function authFetch(url, options = {}) {
  const token = localStorage.getItem('token')

  const headers = {
    ...(options.headers || {}),
    'Content-Type': 'application/json'
  }

  // 和 axios 拦截器保持一致
  if (token) {
    headers.token = token
  }

  const response = await fetch(BASE_URL + url, {
    ...options,
    headers
  })

  // 统一处理 401（模拟 axios 响应拦截器）
  if (response.status === 401) {
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
    window.dispatchEvent(new Event('auth-expired'))
    throw new Error('未登录或登录已过期')
  }

  return response
}
