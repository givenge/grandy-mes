import request from '@/utils/request'
import type { Result, Page, PageQuery } from '@/types/common'
import type { OperLogPageView, OperLogDetailView, OperLogSpecification } from '@/types/operLog'

/**
 * 分页查询操作日志
 */
export function getOperLogPage(
    params: OperLogSpecification & PageQuery
): Promise<Result<Page<OperLogPageView>>> {
    return request({
        url: '/operLog/page',
        method: 'get',
        params
    })
}

/**
 * 获取操作日志详情
 */
export function getOperLogById(id: number): Promise<Result<OperLogDetailView>> {
    return request({
        url: `/operLog/${id}`,
        method: 'get'
    })
}
