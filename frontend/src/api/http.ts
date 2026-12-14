import axios from 'axios'
import { ElMessage } from 'element-plus'

const http = axios.create({
  baseURL: '/api/v1',
  timeout: 15000,
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('openiot_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (resp) => {
    if (resp.config.responseType === 'blob') {
      return resp.data
    }
    const body = resp.data
    if (body && typeof body.code === 'number' && body.code !== 0) {
      ElMessage.error(body.message || '请求失败')
      return Promise.reject(new Error(body.message || 'API error'))
    }
    return body?.data ?? body
  },
  (err) => {
    if (err.response?.status === 401) {
      localStorage.removeItem('openiot_token')
      if (window.location.pathname !== '/login') {
        window.location.href = '/login'
      }
    } else {
      ElMessage.error(err.response?.data?.message || err.message || '网络异常')
    }
    return Promise.reject(err)
  }
)

export default http
