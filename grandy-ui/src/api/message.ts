import request from '@/utils/request'
import type { Result, Page, PageQuery } from '@/types/common'
import type { Message } from '@/types/message'

/**
 * 分页查询消息
 */
export function getMessagePage(params: PageQuery): Promise<Result<Page<Message>>> {
    return request({
        url: '/message/page',
        method: 'get',
        params
    })
}

/**
 * 获取未读消息数量
 */
export function getUnreadCount(): Promise<Result<number>> {
    return request({
        url: '/message/unreadCount',
        method: 'get'
    })
}

/**
 * 标记消息为已读
 */
export function readMessage(data: { id: number }): Promise<Result<void>> {
    return request({
        url: '/message/readMessage',
        method: 'post',
        data
    })
}

/**
 * 全部已读
 */
export function readAllMessages(): Promise<Result<void>> {
    return request({
        url: '/message/readAll',
        method: 'post'
    })
}

/**
 * 删除消息
 */
export function deleteMessage(ids: number[]): Promise<Result<void>> {
    return request({
        url: `/message/${ids.join(',')}`,
        method: 'delete'
    })
}
