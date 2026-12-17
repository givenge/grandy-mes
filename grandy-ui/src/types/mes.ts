export interface MesMaterial {
  id: number
  materialCode: string
  materialName: string
  spec?: string
  materialType: 'RAW' | 'SEMI' | 'FINISHED'
  unit: string
  safetyStock: number
  status: number
  remark?: string
}

export interface MesBomItem {
  id?: number
  childMaterialId: number
  childMaterialCode?: string
  childMaterialName?: string
  childUnit?: string
  quantity: number
  lossRate: number
  remark?: string
}

export interface MesBom {
  id: number
  bomCode: string
  materialId: number
  materialCode?: string
  materialName?: string
  unit?: string
  version: string
  defaultFlag: number
  status: number
  remark?: string
  items?: MesBomItem[]
}

export interface MesWorkshop {
  id: number
  workshopCode: string
  workshopName: string
  managerName?: string
  location?: string
  status: number
  remark?: string
}

export interface MesWorkstation {
  id: number
  stationCode: string
  stationName: string
  workshopId: number
  workshopName?: string
  stationType?: string
  status: number
  remark?: string
}

export interface MesProcess {
  id: number
  processCode: string
  processName: string
  processType?: string
  standardTime: number
  sopTitle?: string
  sopUrl?: string
  sopContent?: string
  status: number
  remark?: string
}

export interface MesRouteStep {
  id?: number
  processId: number
  processCode?: string
  processName?: string
  stepOrder: number
  standardTime: number
  checkPoint: number
  remark?: string
}

export interface MesRoute {
  id: number
  routeCode: string
  routeName: string
  materialId: number
  materialCode?: string
  materialName?: string
  version: string
  defaultFlag: number
  status: number
  remark?: string
  steps?: MesRouteStep[]
}

export interface MesWorkOrder {
  id: number
  orderNo: string
  materialId: number
  materialCode?: string
  materialName?: string
  unit?: string
  routeId?: number
  routeName?: string
  workshopId?: number
  workshopName?: string
  planQty: number
  completedQty: number
  scrapQty: number
  status: 'DRAFT' | 'RELEASED' | 'IN_PROGRESS' | 'COMPLETED' | 'CLOSED'
  priority: number
  planStartTime?: string
  planEndTime?: string
  actualStartTime?: string
  actualEndTime?: string
  remark?: string
}

export interface MesWorkReport {
  id: number
  reportNo: string
  workOrderId: number
  orderNo?: string
  processId?: number
  processName?: string
  workstationId?: number
  stationName?: string
  operatorName?: string
  qualifiedQty: number
  unqualifiedQty: number
  workHours: number
  batchNo?: string
  reportTime: string
  remark?: string
}

export interface MesQualityRecord {
  id: number
  recordNo: string
  workOrderId: number
  orderNo?: string
  workReportId?: number
  inspectType: 'IQC' | 'IPQC' | 'FQC'
  sampleQty: number
  qualifiedQty: number
  unqualifiedQty: number
  result: 'PASS' | 'FAIL'
  defectReason?: string
  disposition?: string
  inspectorName?: string
  inspectTime: string
  remark?: string
}

export interface MesExceptionRecord {
  id: number
  exceptionNo: string
  title: string
  exceptionType: 'EQUIPMENT' | 'MATERIAL' | 'QUALITY' | 'PROCESS'
  severity: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL'
  status: 'OPEN' | 'HANDLING' | 'CLOSED'
  workOrderId?: number
  orderNo?: string
  workstationId?: number
  stationName?: string
  equipmentId?: number
  equipmentName?: string
  description?: string
  reporterName?: string
  handlerName?: string
  handleResult?: string
  occurTime: string
  closeTime?: string
  remark?: string
}

export interface MesEquipment {
  id: number
  equipmentCode: string
  equipmentName: string
  model?: string
  workstationId?: number
  stationName?: string
  status: 'RUNNING' | 'IDLE' | 'MAINTENANCE' | 'FAULT'
  ownerName?: string
  lastInspectionTime?: string
  remark?: string
}

export interface MesEquipmentLog {
  id: number
  equipmentId: number
  equipmentCode?: string
  equipmentName?: string
  logType: 'INSPECTION' | 'REPAIR'
  status: 'OPEN' | 'DONE'
  content: string
  result?: string
  operatorName?: string
  logTime: string
  remark?: string
}

export interface MesInventory {
  id: number
  materialId: number
  materialCode?: string
  materialName?: string
  unit?: string
  safetyStock?: number
  workshopId?: number
  workshopName?: string
  location: string
  batchNo: string
  qty: number
  lockedQty: number
}

export interface MesInventoryTxn {
  id: number
  txnNo: string
  txnType: 'ISSUE' | 'RETURN' | 'INBOUND' | 'ADJUST'
  materialId: number
  materialCode?: string
  materialName?: string
  unit?: string
  workshopId?: number
  workshopName?: string
  workOrderId?: number
  orderNo?: string
  location: string
  batchNo: string
  changeQty: number
  balanceQty: number
  operatorName?: string
  txnTime: string
  remark?: string
}

export interface AgentStatus {
  enabled: boolean
  configured: boolean
  baseUrl: string
  modelName: string
  framework: string
}

export interface AgentSessionItem {
  sessionId: string
  title: string
  updatedAt: string
}

export interface AgentActionConfirm {
  actionId: string
  toolName: string
  title: string
  summary: string
  payload: Record<string, unknown>
  status?: 'PENDING' | 'CONFIRMED' | 'REJECTED'
  resultText?: string
}

export interface MesDefectCode {
  id: number
  defectCode: string
  defectName: string
  category: 'APPEARANCE' | 'FUNCTION' | 'DIMENSION' | 'MATERIAL' | 'ASSEMBLY' | 'OTHER'
  severity: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL'
  solution?: string
  status: number
  remark?: string
}

export interface DefectParetoItem {
  defect: string
  qty: number
  occurrences: number
  ratioPercent: number
  cumulativePercent: number
}

export interface DefectParetoResult {
  totalFailRecords: number
  totalDefectQty: number
  items: DefectParetoItem[]
}

export interface MesTraceRecord {
  id: number
  snCode: string
  batchNo: string
  materialId: number
  materialCode?: string
  materialName?: string
  workOrderId: number
  orderNo?: string
  processId?: number
  processName?: string
  workstationId?: number
  stationName?: string
  equipmentId?: number
  equipmentCode?: string
  equipmentName?: string
  componentMaterialId?: number
  componentMaterialCode?: string
  componentMaterialName?: string
  componentBatchNo?: string
  operatorName?: string
  qcResult: 'PASS' | 'FAIL'
  traceTime: string
  remark?: string
}

export interface TraceSearchResult {
  summary: {
    direction: 'FORWARD' | 'BACKWARD'
    keyword: string
    recordCount: number
    affectedSnCount: number
    affectedSns: string[]
    affectedOrders: string[]
    componentBatches: string[]
    failRecordCount: number
    relatedQualityCount: number
    relatedExceptionCount: number
  }
  records: MesTraceRecord[]
  qualityRecords: MesQualityRecord[]
  exceptions: MesExceptionRecord[]
}

export interface WorkOrderKittingItem {
  materialId: number
  materialCode: string
  materialName: string
  unit: string
  unitQty: number
  lossRate: number
  requiredQty: number
  availableQty: number
  shortageQty: number
  kittingRatePercent: number
  ready: boolean
}

export interface WorkOrderKittingResult {
  workOrderId: number
  orderNo: string
  materialCode: string
  materialName: string
  planQty: number
  completedQty: number
  remainingQty: number
  hasBom: boolean
  bomCode?: string
  bomVersion?: string
  isReady: boolean
  kittingRatePercent: number
  totalItemCount?: number
  readyItemCount?: number
  shortageItemCount?: number
  message?: string
  items: WorkOrderKittingItem[]
}

export interface MesDispatchTask {
  id: number
  taskNo: string
  workOrderId: number
  orderNo?: string
  materialCode?: string
  materialName?: string
  processId: number
  processCode?: string
  processName?: string
  sopTitle?: string
  sopUrl?: string
  sopContent?: string
  workshopId?: number
  workshopName?: string
  workstationId?: number
  stationCode?: string
  stationName?: string
  equipmentId?: number
  equipmentName?: string
  shiftName: string
  operatorName?: string
  planQty: number
  completedQty: number
  planStartTime: string
  planEndTime: string
  actualStartTime?: string
  actualEndTime?: string
  priority: number
  status: 'PENDING' | 'IN_PROGRESS' | 'PAUSED' | 'COMPLETED'
  overdue?: boolean
  remark?: string
}

export interface DispatchGanttResult {
  summary: {
    total: number
    pending: number
    inProgress: number
    paused: number
    completed: number
    overdueCount: number
  }
  workstations: string[]
  stationLoad: Record<string, number>
  tasks: MesDispatchTask[]
}

export interface PokaYokeCheckResult {
  allowed: boolean
  blockedReason?: string
  checkPoint: number
  prevProcessName?: string
  processName?: string
  sopTitle?: string
  sopUrl?: string
  sopContent?: string
}

export interface MesEquipmentOee {
  id: number
  equipmentId: number
  equipmentCode?: string
  equipmentName?: string
  equipmentStatus?: string
  recordDate: string
  shiftName: string
  plannedMinutes: number
  downtimeMinutes: number
  downtimeReason?: string
  idealCycleSec: number
  totalOutput: number
  goodOutput: number
  availabilityRate: number
  performanceRate: number
  qualityRate: number
  oeeRate: number
  sourceType: 'MANUAL' | 'MQTT'
  remark?: string
}

export interface OeeDashboardResult {
  summary: {
    recordCount: number
    avgAvailability: number
    avgPerformance: number
    avgQuality: number
    avgOee: number
    totalDowntimeMinutes: number
  }
  equipmentComparison: Array<{ equipmentName: string; oeeRate: number }>
  downtimeReasons: Array<{ reason: string; minutes: number }>
  records: MesEquipmentOee[]
}

export interface MqttIngestionStatus {
  enabled: boolean
  connected: boolean
  brokerUrl: string
  topic: string
  receivedCount: number
  lastMessageTime?: string
  lastError?: string
}

export interface WorkOrderTravelerResult {
  order: MesWorkOrder
  steps: Array<{
    stepOrder: number
    processCode: string
    processName: string
    standardTime: number
    checkPoint: number
    sopTitle?: string
  }>
  dispatches: MesDispatchTask[]
  kitting: WorkOrderKittingResult
  qrPayload: string
  zpl?: string
}

export interface InspectionBriefResult {
  inspectTime: string
  riskLevel: 'LOW' | 'MEDIUM' | 'HIGH'
  riskCount: number
  overdueDispatchCount: number
  openExceptionCount: number
  faultEquipmentCount: number
  lowOeeEquipmentCount: number
  lowStockCount: number
  avgOee: number
  yieldRate: number
  findings: string[]
  recommendations: string[]
  markdown: string
}

export interface MesInspectTemplateItem {
  id?: number
  itemName: string
  inspectMethod?: string
  standardValue?: string
  lowerLimit?: number | null
  upperLimit?: number | null
  unit?: string
  itemOrder: number
  remark?: string
  measuredValue?: number | null
}

export interface MesInspectTemplate {
  id: number
  templateCode: string
  templateName: string
  materialId?: number
  materialCode?: string
  materialName?: string
  inspectType: 'IQC' | 'IPQC' | 'FQC'
  version: string
  status: number
  remark?: string
  items?: MesInspectTemplateItem[]
}

export interface MesReworkOrder {
  id: number
  reworkNo: string
  qualityRecordId?: number
  qualityRecordNo?: string
  workOrderId: number
  orderNo?: string
  materialId: number
  materialCode?: string
  materialName?: string
  defectCode?: string
  reworkQty: number
  completedQty: number
  scrapQty: number
  rootCause?: string
  correctiveAction?: string
  ownerName?: string
  status: 'OPEN' | 'IN_PROGRESS' | 'CLOSED'
  planFinishTime?: string
  actualFinishTime?: string
  remark?: string
}
