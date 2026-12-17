// 消息
export interface Message {
    id: number
    type: string
    title: string
    content: string
    isRead: boolean
    createTime?: string
    extras?: Record<string, any>
}
