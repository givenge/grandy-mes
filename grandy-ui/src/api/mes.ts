import request from '@/utils/request'
import type { Result, Page as PageResult } from '@/types/common'
import type {
  MesMaterial,
  MesBom,
  MesWorkshop,
  MesWorkstation,
  MesProcess,
  MesRoute,
  MesWorkOrder,
  MesWorkReport,
  MesQualityRecord,
  MesExceptionRecord,
  MesEquipment,
  MesEquipmentLog,
  MesInventory,
  MesInventoryTxn,
  MesDefectCode,
  DefectParetoResult,
  MesTraceRecord,
  TraceSearchResult,
  WorkOrderKittingResult,
  MesDispatchTask,
  DispatchGanttResult,
  PokaYokeCheckResult,
  MesEquipmentOee,
  OeeDashboardResult,
  MqttIngestionStatus,
  WorkOrderTravelerResult,
  InspectionBriefResult,
  MesInspectTemplate,
  MesReworkOrder,
  AgentStatus,
  AgentSessionItem
} from '@/types/mes'

// 物料主数据
export const getMaterialPage = (params: Record<string, unknown>) =>
  request.get<unknown, Result<PageResult<MesMaterial>>>('/mes/material/page', { params })
export const getMaterialList = (params?: Record<string, unknown>) =>
  request.get<unknown, Result<MesMaterial[]>>('/mes/material/list', { params })
export const addMaterial = (data: Record<string, unknown>) => request.post('/mes/material', data)
export const updateMaterial = (data: Record<string, unknown>) => request.put('/mes/material', data)
export const deleteMaterial = (ids: number[]) => request.delete(`/mes/material/${ids.join(',')}`)

// BOM
export const getBomPage = (params: Record<string, unknown>) =>
  request.get<unknown, Result<PageResult<MesBom>>>('/mes/bom/page', { params })
export const getBomDetail = (id: number) => request.get<unknown, Result<MesBom>>(`/mes/bom/${id}`)
export const addBom = (data: Record<string, unknown>) => request.post('/mes/bom', data)
export const updateBom = (data: Record<string, unknown>) => request.put('/mes/bom', data)
export const deleteBom = (ids: number[]) => request.delete(`/mes/bom/${ids.join(',')}`)

// 车间与工位
export const getWorkshopPage = (params: Record<string, unknown>) =>
  request.get<unknown, Result<PageResult<MesWorkshop>>>('/mes/workshop/page', { params })
export const getWorkshopList = () => request.get<unknown, Result<MesWorkshop[]>>('/mes/workshop/list')
export const addWorkshop = (data: Record<string, unknown>) => request.post('/mes/workshop', data)
export const updateWorkshop = (data: Record<string, unknown>) => request.put('/mes/workshop', data)
export const deleteWorkshop = (ids: number[]) => request.delete(`/mes/workshop/${ids.join(',')}`)

export const getWorkstationPage = (params: Record<string, unknown>) =>
  request.get<unknown, Result<PageResult<MesWorkstation>>>('/mes/workstation/page', { params })
export const getWorkstationList = () => request.get<unknown, Result<MesWorkstation[]>>('/mes/workstation/list')
export const addWorkstation = (data: Record<string, unknown>) => request.post('/mes/workstation', data)
export const updateWorkstation = (data: Record<string, unknown>) => request.put('/mes/workstation', data)
export const deleteWorkstation = (ids: number[]) => request.delete(`/mes/workstation/${ids.join(',')}`)

// 工序与工艺路线
export const getProcessPage = (params: Record<string, unknown>) =>
  request.get<unknown, Result<PageResult<MesProcess>>>('/mes/process/page', { params })
export const getProcessList = () => request.get<unknown, Result<MesProcess[]>>('/mes/process/list')
export const addProcess = (data: Record<string, unknown>) => request.post('/mes/process', data)
export const updateProcess = (data: Record<string, unknown>) => request.put('/mes/process', data)
export const deleteProcess = (ids: number[]) => request.delete(`/mes/process/${ids.join(',')}`)

export const getRoutePage = (params: Record<string, unknown>) =>
  request.get<unknown, Result<PageResult<MesRoute>>>('/mes/route/page', { params })
export const getRouteList = () => request.get<unknown, Result<MesRoute[]>>('/mes/route/list')
export const getRouteDetail = (id: number) => request.get<unknown, Result<MesRoute>>(`/mes/route/${id}`)
export const addRoute = (data: Record<string, unknown>) => request.post('/mes/route', data)
export const updateRoute = (data: Record<string, unknown>) => request.put('/mes/route', data)
export const deleteRoute = (ids: number[]) => request.delete(`/mes/route/${ids.join(',')}`)

// 生产工单
export const getWorkOrderPage = (params: Record<string, unknown>) =>
  request.get<unknown, Result<PageResult<MesWorkOrder>>>('/mes/workOrder/page', { params })
export const getWorkOrderList = () => request.get<unknown, Result<MesWorkOrder[]>>('/mes/workOrder/list')
export const getProductionSummary = () => request.get<unknown, Result<Record<string, unknown>>>('/mes/workOrder/summary')
export const addWorkOrder = (data: Record<string, unknown>) => request.post('/mes/workOrder', data)
export const updateWorkOrder = (data: Record<string, unknown>) => request.put('/mes/workOrder', data)
export const releaseWorkOrder = (id: number) => request.post(`/mes/workOrder/${id}/release`)
export const startWorkOrder = (id: number) => request.post(`/mes/workOrder/${id}/start`)
export const completeWorkOrder = (id: number) => request.post(`/mes/workOrder/${id}/complete`)
export const closeWorkOrder = (id: number) => request.post(`/mes/workOrder/${id}/close`)
export const checkWorkOrderKitting = (id: number) =>
  request.get<unknown, Result<WorkOrderKittingResult>>(`/mes/workOrder/${id}/kitting`)
export const deleteWorkOrder = (ids: number[]) => request.delete(`/mes/workOrder/${ids.join(',')}`)

// 工序报工
export const getWorkReportPage = (params: Record<string, unknown>) =>
  request.get<unknown, Result<PageResult<MesWorkReport>>>('/mes/workReport/page', { params })
export const addWorkReport = (data: Record<string, unknown>) => request.post('/mes/workReport', data)
export const deleteWorkReport = (ids: number[]) => request.delete(`/mes/workReport/${ids.join(',')}`)

// 质检记录
export const getQualityPage = (params: Record<string, unknown>) =>
  request.get<unknown, Result<PageResult<MesQualityRecord>>>('/mes/quality/page', { params })
export const addQuality = (data: Record<string, unknown>) => request.post('/mes/quality', data)
export const updateQuality = (data: Record<string, unknown>) => request.put('/mes/quality', data)
export const deleteQuality = (ids: number[]) => request.delete(`/mes/quality/${ids.join(',')}`)

// 生产异常
export const getExceptionPage = (params: Record<string, unknown>) =>
  request.get<unknown, Result<PageResult<MesExceptionRecord>>>('/mes/exception/page', { params })
export const addException = (data: Record<string, unknown>) => request.post('/mes/exception', data)
export const handleException = (id: number, data: Record<string, unknown>) =>
  request.post(`/mes/exception/${id}/handle`, data)
export const closeException = (id: number, data: Record<string, unknown>) =>
  request.post(`/mes/exception/${id}/close`, data)

// 设备运维
export const getEquipmentPage = (params: Record<string, unknown>) =>
  request.get<unknown, Result<PageResult<MesEquipment>>>('/mes/equipment/page', { params })
export const getEquipmentList = () => request.get<unknown, Result<MesEquipment[]>>('/mes/equipment/list')
export const addEquipment = (data: Record<string, unknown>) => request.post('/mes/equipment', data)
export const updateEquipment = (data: Record<string, unknown>) => request.put('/mes/equipment', data)
export const deleteEquipment = (ids: number[]) => request.delete(`/mes/equipment/${ids.join(',')}`)

export const getEquipmentLogPage = (params: Record<string, unknown>) =>
  request.get<unknown, Result<PageResult<MesEquipmentLog>>>('/mes/equipmentLog/page', { params })
export const addEquipmentLog = (data: Record<string, unknown>) => request.post('/mes/equipmentLog', data)
export const updateEquipmentLog = (data: Record<string, unknown>) => request.put('/mes/equipmentLog', data)

// 线边库存
export const getInventoryPage = (params: Record<string, unknown>) =>
  request.get<unknown, Result<PageResult<MesInventory>>>('/mes/inventory/page', { params })
export const getInventoryTxnPage = (params: Record<string, unknown>) =>
  request.get<unknown, Result<PageResult<MesInventoryTxn>>>('/mes/inventory/txn/page', { params })
export const executeInventoryTxn = (data: Record<string, unknown>) => request.post('/mes/inventory/txn', data)

// 标准缺陷代码库
export const getDefectCodePage = (params: Record<string, unknown>) =>
  request.get<unknown, Result<PageResult<MesDefectCode>>>('/mes/defectCode/page', { params })
export const getDefectCodeList = (params?: Record<string, unknown>) =>
  request.get<unknown, Result<MesDefectCode[]>>('/mes/defectCode/list', { params })
export const getDefectPareto = (topN = 10) =>
  request.get<unknown, Result<DefectParetoResult>>('/mes/defectCode/pareto', { params: { topN } })
export const addDefectCode = (data: Record<string, unknown>) => request.post('/mes/defectCode', data)
export const updateDefectCode = (data: Record<string, unknown>) => request.put('/mes/defectCode', data)
export const deleteDefectCode = (ids: number[]) => request.delete(`/mes/defectCode/${ids.join(',')}`)

// 生产批次/SN 追溯
export const getTracePage = (params: Record<string, unknown>) =>
  request.get<unknown, Result<PageResult<MesTraceRecord>>>('/mes/trace/page', { params })
export const searchTrace = (direction: 'FORWARD' | 'BACKWARD', keyword: string) =>
  request.get<unknown, Result<TraceSearchResult>>('/mes/trace/search', { params: { direction, keyword } })
export const addTraceRecord = (data: Record<string, unknown>) => request.post('/mes/trace', data)
export const deleteTraceRecord = (ids: number[]) => request.delete(`/mes/trace/${ids.join(',')}`)

// 工序防错预检与电子 SOP
export const checkWorkReportPokaYoke = (workOrderId?: number, processId?: number) =>
  request.get<unknown, Result<PokaYokeCheckResult>>('/mes/workReport/checkPokaYoke', {
    params: { workOrderId, processId }
  })

// 工位排产与派工
export const getDispatchPage = (params: Record<string, unknown>) =>
  request.get<unknown, Result<PageResult<MesDispatchTask>>>('/mes/dispatch/page', { params })
export const getDispatchGantt = (params?: Record<string, unknown>) =>
  request.get<unknown, Result<DispatchGanttResult>>('/mes/dispatch/gantt', { params })
export const autoScheduleWorkOrder = (workOrderId: number, params?: Record<string, unknown>) =>
  request.post<unknown, Result<number[]>>(`/mes/dispatch/autoSchedule/${workOrderId}`, null, { params })
export const addDispatchTask = (data: Record<string, unknown>) => request.post('/mes/dispatch', data)
export const updateDispatchTask = (data: Record<string, unknown>) => request.put('/mes/dispatch', data)
export const startDispatchTask = (id: number) => request.post(`/mes/dispatch/${id}/start`)
export const pauseDispatchTask = (id: number) => request.post(`/mes/dispatch/${id}/pause`)
export const completeDispatchTask = (id: number) => request.post(`/mes/dispatch/${id}/complete`)
export const deleteDispatchTask = (ids: number[]) => request.delete(`/mes/dispatch/${ids.join(',')}`)

// 设备 OEE 与 MQTT 遥测采集
export const getOeeDashboard = (recordDate?: string) =>
  request.get<unknown, Result<OeeDashboardResult>>('/mes/oee/dashboard', { params: recordDate ? { recordDate } : undefined })
export const getOeePage = (params: Record<string, unknown>) =>
  request.get<unknown, Result<PageResult<MesEquipmentOee>>>('/mes/oee/page', { params })
export const addOeeRecord = (data: Record<string, unknown>) => request.post('/mes/oee', data)
export const updateOeeRecord = (data: Record<string, unknown>) => request.put('/mes/oee', data)
export const deleteOeeRecord = (ids: number[]) => request.delete(`/mes/oee/${ids.join(',')}`)
export const getMqttStatus = () => request.get<unknown, Result<MqttIngestionStatus>>('/mes/oee/mqtt/status')
export const simulateMqttTelemetry = (data: Record<string, unknown>) =>
  request.post<unknown, Result<Record<string, unknown>>>('/mes/oee/telemetry/simulate', data)

// Excel 导入导出 & 工单流转卡
async function downloadExcelFile(path: string, defaultFileName: string, params?: Record<string, unknown>) {
  const baseUrl = import.meta.env.VITE_APP_BASE_API || '/api'
  const token = localStorage.getItem('token')
  const qs = new URLSearchParams()
  if (params) {
    Object.entries(params).forEach(([k, v]) => {
      if (v !== undefined && v !== null && v !== '') qs.set(k, String(v))
    })
  }
  const url = `${baseUrl}${path}${qs.toString() ? '?' + qs.toString() : ''}`
  const res = await fetch(url, {
    method: 'GET',
    credentials: 'include',
    headers: token && token !== 'logged_in' ? { Authorization: `Bearer ${token}`, token } : {}
  })
  if (!res.ok) throw new Error(`导出失败 (${res.status})`)
  const blob = await res.blob()
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = defaultFileName
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(link.href)
}

export const downloadMaterialTemplate = () => downloadExcelFile('/mes/material/template', '物料导入模板.xlsx')
export const exportMaterialsExcel = (params?: Record<string, unknown>) =>
  downloadExcelFile('/mes/material/export', '物料清单.xlsx', params)
export const importMaterialsExcel = (file: File) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.post<unknown, Result<{ total: number; inserted: number; updated: number; skipped: number; errors: string[] }>>(
    '/mes/material/import',
    formData,
    { headers: { 'Content-Type': 'multipart/form-data' } }
  )
}
export const exportWorkOrdersExcel = (params?: Record<string, unknown>) =>
  downloadExcelFile('/mes/workOrder/export', '生产工单.xlsx', params)
export const getWorkOrderTraveler = (id: number) =>
  request.get<unknown, Result<WorkOrderTravelerResult>>(`/mes/workOrder/${id}/traveler`)
export const getWorkOrderZpl = (id: number) =>
  request.get<unknown, Result<string>>(`/mes/workOrder/${id}/zpl`)

// MES 附件上传（MinIO/OSS，开发环境降级本地）
export const uploadMesFile = (file: File) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.post<unknown, Result<{ url: string; fileName: string; storage: string }>>(
    '/mes/file/upload',
    formData,
    { headers: { 'Content-Type': 'multipart/form-data' } }
  )
}

// MES 智能巡检
export const getLatestInspection = () =>
  request.get<unknown, Result<InspectionBriefResult>>('/mes/agent/inspection/latest')
export const runPlantInspection = () =>
  request.post<unknown, Result<InspectionBriefResult>>('/mes/agent/inspection/run')

// 检验方案模板
export const getInspectTemplatePage = (params: Record<string, unknown>) =>
  request.get<unknown, Result<PageResult<MesInspectTemplate>>>('/mes/inspectTemplate/page', { params })
export const getInspectTemplateList = (params?: Record<string, unknown>) =>
  request.get<unknown, Result<MesInspectTemplate[]>>('/mes/inspectTemplate/list', { params })
export const getInspectTemplateDetail = (id: number) =>
  request.get<unknown, Result<MesInspectTemplate>>(`/mes/inspectTemplate/${id}`)
export const matchInspectTemplate = (materialId?: number, inspectType?: string) =>
  request.get<unknown, Result<MesInspectTemplate | null>>('/mes/inspectTemplate/match', {
    params: { materialId, inspectType }
  })
export const addInspectTemplate = (data: Record<string, unknown>) => request.post('/mes/inspectTemplate', data)
export const updateInspectTemplate = (data: Record<string, unknown>) => request.put('/mes/inspectTemplate', data)
export const deleteInspectTemplate = (ids: number[]) => request.delete(`/mes/inspectTemplate/${ids.join(',')}`)

// 不良品返工与 CAPA
export const getReworkPage = (params: Record<string, unknown>) =>
  request.get<unknown, Result<PageResult<MesReworkOrder>>>('/mes/rework/page', { params })
export const createReworkFromQuality = (qualityRecordId: number) =>
  request.post<unknown, Result<number>>(`/mes/rework/fromQuality/${qualityRecordId}`)
export const addReworkOrder = (data: Record<string, unknown>) => request.post('/mes/rework', data)
export const updateReworkOrder = (data: Record<string, unknown>) => request.put('/mes/rework', data)
export const startReworkOrder = (id: number) => request.post(`/mes/rework/${id}/start`)
export const closeReworkOrder = (id: number, data: Record<string, unknown>) => request.post(`/mes/rework/${id}/close`, data)
export const deleteReworkOrder = (ids: number[]) => request.delete(`/mes/rework/${ids.join(',')}`)

// MES Agent
export const getAgentStatus = () => request.get<unknown, Result<AgentStatus>>('/mes/agent/status')
export const getAgentSessions = () => request.get<unknown, Result<AgentSessionItem[]>>('/mes/agent/sessions')
export const getAgentSessionMessages = (sessionId: string) =>
  request.get<unknown, Result<Record<string, unknown>[]>>(`/mes/agent/sessions/${sessionId}/messages`)
export const deleteAgentSession = (sessionId: string) => request.delete(`/mes/agent/sessions/${sessionId}`)
export const confirmAgentAction = (actionId: string) =>
  request.post<unknown, Result<Record<string, unknown>>>(`/mes/agent/action/${actionId}/confirm`)
export const rejectAgentAction = (actionId: string) =>
  request.post<unknown, Result<Record<string, unknown>>>(`/mes/agent/action/${actionId}/reject`)

export async function streamAgentChat(
  sessionId: string,
  message: string,
  onEvent: (event: string, data: Record<string, unknown>) => void,
  signal?: AbortSignal
): Promise<void> {
  const baseUrl = import.meta.env.VITE_APP_BASE_API || '/api'
  const token = localStorage.getItem('token')
  const response = await fetch(`${baseUrl}/mes/agent/chat/stream`, {
    method: 'POST',
    credentials: 'include',
    headers: {
      'Content-Type': 'application/json',
      ...(token && token !== 'logged_in' ? { Authorization: `Bearer ${token}`, token } : {})
    },
    body: JSON.stringify({ sessionId, message }),
    signal
  })

  if (!response.ok || !response.body) {
    throw new Error(`请求失败 (${response.status})`)
  }

  const reader = response.body.getReader()
  const decoder = new TextDecoder('utf-8')
  let buffer = ''
  let currentEvent = 'message'

  while (true) {
    const { done, value } = await reader.read()
    if (done) break
    buffer += decoder.decode(value, { stream: true })
    const lines = buffer.split(/\r?\n/)
    buffer = lines.pop() ?? ''

    for (const line of lines) {
      if (line.startsWith('event:')) {
        currentEvent = line.slice(6).trim()
      } else if (line.startsWith('data:')) {
        const raw = line.slice(5).trim()
        if (!raw) continue
        try {
          onEvent(currentEvent, JSON.parse(raw))
        } catch {
          onEvent(currentEvent, { raw })
        }
      } else if (line === '') {
        currentEvent = 'message'
      }
    }
  }
}
