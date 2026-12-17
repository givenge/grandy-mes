// 操作日志页面视图
export interface OperLogPageView {
    id: number
    title?: string
    businessType?: number
    method?: string
    requestMethod?: string
    operatorType?: number
    operName?: string
    operUrl?: string
    operIp?: string
    operLocation?: string
    operParam?: string
    jsonResult?: string
    status?: number
    errorMsg?: string
    operTime?: string
}

// 操作日志详情视图
export interface OperLogDetailView {
    id: number
    title?: string
    businessType?: number
    method?: string
    requestMethod?: string
    operatorType?: number
    operName?: string
    operUrl?: string
    operIp?: string
    operLocation?: string
    operParam?: string
    jsonResult?: string
    status?: number
    errorMsg?: string
    operTime?: string
}

// 操作日志查询条件
export interface OperLogSpecification {
    operName?: string
    operatorType?: number
    businessType?: number
}
