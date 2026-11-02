import axios from 'axios';
import { ElMessage } from 'element-plus';
// 延迟导入路由（避免循环依赖）
import router from '../router/router.js'; 

// 创建axios实例
const request = axios.create({
  baseURL: 'http://127.0.0.1:8080',
  timeout: 5000
});

// 请求拦截器：处理Token
request.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => {
    ElMessage.error('请求发送失败，请稍后重试');
    return Promise.reject(error);
  }
);

// 响应拦截器：处理响应和错误（含401处理）
request.interceptors.response.use(
  (response) => {
    const res = response.data;
    // 业务状态码处理（后端自定义code）
    if (res.code !== 0) {
      ElMessage.error(res.message || '操作失败');
      return Promise.reject(res.message);
    }
    return res;
  },
  (error) => {
    // HTTP状态码处理（如401、500等）
    if (error.response) {
      const { status } = error.response;

      // 401：未授权（Token过期/未登录）
      if (status === 401) {
        // 清除本地存储的Token和用户信息
        localStorage.removeItem('token');
        localStorage.removeItem('role');
        localStorage.removeItem('username');

        // 避免已在登录页时重复跳转
        if (!router.currentRoute.value.path.includes('/login')) {
          ElMessage.warning('登录已过期，请重新登录');
          router.push('/login'); // 跳转到登录页（根据你的登录页路由调整）
        }
        return Promise.reject('登录已过期');
      }

      // 其他HTTP错误状态码
      if (status === 500) {
        ElMessage.error('服务器异常，请稍后重试');
      } else if (status === 404) {
        ElMessage.error('请求的接口不存在');
      } else {
        ElMessage.error(`请求错误（${status}）`);
      }
    } else {
      // 无响应（如网络断开）
      ElMessage.error('网络异常，请检查连接');
    }
    return Promise.reject(error);
  }
);

export default request;