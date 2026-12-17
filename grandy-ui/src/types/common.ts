// 通用响应类型
export interface Result<T = any> {
    code: number
    msg: string
    data: T
}

// 分页参数
export interface PageQuery {
    pageNum?: number
    pageSize?: number
    orderBy?: string
}

// 分页响应
export interface Page<T> {
    totalRowCount: number
    totalPageCount: number
    rows: T[]
}
