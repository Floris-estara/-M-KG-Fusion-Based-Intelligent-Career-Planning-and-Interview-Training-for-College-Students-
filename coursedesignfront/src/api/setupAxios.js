import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '../router/router.js'
import { API_BASE } from '../config/api.js'

axios.defaults.baseURL = API_BASE
axios.defaults.timeout = 30000

axios.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

axios.interceptors.response.use(
  (response) => {
    const res = response.data
    if (res == null) {
      return response
    }
    if (res.code !== 0 && res.code !== 200) {
      ElMessage.error(res.msg || res.message || '请求失败')
      return Promise.reject(new Error(res.msg || 'Error'))
    }
    return response
  },
  (error) => {
    const status = error.response?.status
    const data = error.response?.data
    const code = data?.code
    if (status === 401 || code === 401) {
      ElMessage.warning('登录已过期或未登录，请重新登录')
      localStorage.removeItem('token')
      localStorage.removeItem('username')
      localStorage.removeItem('role')
      localStorage.removeItem('userId')
      if (router.currentRoute.value.path !== '/login') {
        router.push({ path: '/login', query: { redirect: router.currentRoute.value.fullPath } })
      }
    } else if (status === 403 || code === 403) {
      ElMessage.error(data?.msg || '没有权限执行此操作')
    } else {
      ElMessage.error(error.message || '网络错误')
    }
    return Promise.reject(error)
  }
)
