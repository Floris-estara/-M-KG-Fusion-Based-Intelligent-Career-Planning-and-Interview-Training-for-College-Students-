/** 后端 Spring Boot 根地址（开发/生产通过 .env 配置）；去掉末尾 /，避免 //admin 路径异常 */
const raw = import.meta.env.VITE_API_BASE_URL || 'http://127.0.0.1:8080'
export const API_BASE = String(raw).replace(/\/$/, '')
