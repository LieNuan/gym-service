/**
 * 环境配置
 * 开发期后端地址：
 * - 开发者工具模拟器可用 http://localhost:8080
 * - 真机预览必须改成电脑的局域网 IP，例如 http://192.168.1.10:8080
 */
const isDev = true

const BASE_URL_MAP = {
  dev: 'http://localhost:8080',
  prod: 'https://api.example.com',
}

export const baseUrl = isDev ? BASE_URL_MAP.dev : BASE_URL_MAP.prod
