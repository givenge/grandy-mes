import axios, { AxiosInstance, AxiosResponse } from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'
import { useUserStore } from '@/store/modules/user'

// 创建 axios 实例
const service: AxiosInstance = axios.create({
    baseURL: import.meta.env.VITE_APP_BASE_API || '/api',
    timeout: 15000
})

// 请求拦截器
service.interceptors.request.use(
    (config) => {
        // 从 localStorage 获取 token
        const token = localStorage.getItem('token')
        if (token) {
            config.headers['Authorization'] = `Bearer ${token}`
        }
        return config
    },
    (error) => {
        console.error('请求错误：', error)
        return Promise.reject(error)
    }
)

// 响应拦截器
service.interceptors.response.use(
    (response: AxiosResponse) => {
        const res = response.data

        // 如果返回的是文件流，直接返回
        if (response.config.responseType === 'blob') {
            return response
        }

        // 根据后端返回的 code 判断请求是否成功
        if (res.code !== undefined && res.code !== 200) {
            ElMessage.error(res.msg || '请求失败')

            // 401: 未登录或 token 过期
            if (res.code === 401) {
                useUserStore().clearToken()
                router.push('/login')
            }

            return Promise.reject(new Error(res.msg || '请求失败'))
        }

        return res
    },
    (error) => {
        console.error('响应错误：', error)

        if (error.response) {
            const status = error.response.status

            switch (status) {
                case 401:
                    ElMessage.error('暂无权限，请重新登录')
                    useUserStore().clearToken()
                    router.push('/login')
                    break
                case 403:
                    ElMessage.error('权限不足，请联系管理员')
                    break
                case 404:
                    ElMessage.error('请求的资源不存在')
                    break
                case 500:
                    ElMessage.error('服务器内部错误')
                    break
                default:
                    ElMessage.error(error.message || '请求失败')
            }
        } else {
            ElMessage.error('网络错误，请检查网络连接')
        }

        return Promise.reject(error)
    }
)

export default service
