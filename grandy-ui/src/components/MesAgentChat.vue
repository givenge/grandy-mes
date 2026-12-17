<template>
  <div class="agent-layout" :class="{ 'is-compact': compact }">
    <aside v-if="!compact" class="session-panel">
      <div class="session-list">
        <div
          v-for="item in sessions"
          :key="item.sessionId"
          class="session-item"
          :class="{ active: item.sessionId === currentSessionId }"
          @click="selectSession(item.sessionId)"
        >
          <span class="session-title">{{ item.title }}</span>
          <el-button
            link
            type="danger"
            :icon="Delete"
            class="session-delete"
            @click.stop="handleDeleteSession(item.sessionId)"
          />
        </div>
        <el-empty v-if="sessions.length === 0" description="暂无会话" :image-size="56" />
      </div>
    </aside>

    <section class="chat-panel">
      <div v-if="compact" class="compact-toolbar">
        <el-select
          v-model="currentSessionId"
          size="small"
          placeholder="当前会话"
          class="compact-session-select"
          @change="selectSession"
        >
          <el-option
            v-for="item in sessions"
            :key="item.sessionId"
            :label="item.title"
            :value="item.sessionId"
          />
        </el-select>
        <el-button size="small" :icon="Plus" @click="startNewSession">新会话</el-button>
      </div>

      <div ref="messagesRef" class="message-viewport" @scroll="handleScroll">
        <div class="message-column">
          <div v-if="messages.length === 0" class="quick-prompts">
            <button
              v-for="prompt in quickPrompts"
              :key="prompt"
              type="button"
              class="prompt-chip"
              @click="sendMessage(prompt)"
            >
              {{ prompt }}
            </button>
          </div>

          <div
            v-for="msg in messages"
            :key="msg.id"
            class="turn-block"
            :class="msg.role"
          >
            <template v-if="msg.role === 'user'">
              <div class="user-bubble">{{ msg.content }}</div>
              <div class="turn-meta user-meta">
                <span class="meta-time">{{ msg.createdAt }}</span>
                <button
                  type="button"
                  class="icon-btn"
                  title="复制"
                  @click="copyText(msg.content)"
                >
                  <el-icon><CopyDocument /></el-icon>
                </button>
              </div>
            </template>

            <template v-else>
              <div class="assistant-header">
                <span class="assistant-avatar" aria-hidden="true">
                  <svg viewBox="0 0 32 32" width="30" height="30" fill="none" xmlns="http://www.w3.org/2000/svg">
                    <defs>
                      <linearGradient :id="gradientId" x1="2" y1="2" x2="30" y2="30" gradientUnits="userSpaceOnUse">
                        <stop offset="0%" stop-color="#0f172a" />
                        <stop offset="55%" stop-color="#1d4ed8" />
                        <stop offset="100%" stop-color="#06b6d4" />
                      </linearGradient>
                    </defs>
                    <rect width="32" height="32" rx="9" :fill="`url(#${gradientId})`" />
                    <path
                      d="M16 9.5a6.5 6.5 0 1 0 0 13 6.5 6.5 0 0 0 0-13Zm0-2.5v2m0 14v2M7 16h2m14 0h2M9.6 9.6l1.4 1.4m10 10 1.4 1.4m0-12.8-1.4 1.4m-10 10-1.4 1.4"
                      stroke="#e0f2fe"
                      stroke-width="1.7"
                      stroke-linecap="round"
                    />
                    <circle cx="16" cy="16" r="2.6" fill="#38bdf8" />
                    <circle cx="16" cy="16" r="1.1" fill="#ffffff" />
                  </svg>
                </span>
                <span class="assistant-name">MES AGENT</span>
              </div>

              <div v-if="msg.steps && msg.steps.length" class="steps-box">
                <button
                  type="button"
                  class="steps-toggle"
                  @click="msg.stepsExpanded = !msg.stepsExpanded"
                >
                  <el-icon v-if="msg.streaming" class="step-status-icon is-loading">
                    <Loading />
                  </el-icon>
                  <el-icon v-else class="step-status-icon is-done">
                    <CircleCheckFilled />
                  </el-icon>
                  <span>
                    {{ msg.streaming ? `正在执行 (${msg.steps.length} 个步骤)` : `已完成 ${msg.steps.length} 个步骤` }}
                  </span>
                  <el-icon class="chevron" :class="{ expanded: msg.stepsExpanded }">
                    <ArrowDown />
                  </el-icon>
                </button>

                <div v-show="msg.stepsExpanded" class="steps-timeline">
                  <div
                    v-for="step in msg.steps"
                    :key="step.id"
                    class="step-card"
                    :class="[step.status.toLowerCase(), { expandable: hasStepDetail(step) }]"
                  >
                    <button
                      type="button"
                      class="step-item-btn"
                      :disabled="!hasStepDetail(step)"
                      @click="step.expanded = !step.expanded"
                    >
                      <el-icon class="step-item-icon">
                        <Opportunity v-if="step.kind === 'thinking'" />
                        <Tools v-else />
                      </el-icon>
                      <span class="step-item-label">{{ step.label }}</span>
                      <span v-if="step.status === 'RUNNING'" class="step-badge running">执行中</span>
                      <span v-else-if="step.status === 'ERROR'" class="step-badge error">失败</span>
                      <el-icon
                        v-if="hasStepDetail(step)"
                        class="step-chevron"
                        :class="{ expanded: step.expanded }"
                      >
                        <ArrowDown />
                      </el-icon>
                    </button>

                    <div v-if="step.expanded && hasStepDetail(step)" class="step-detail">
                      <template v-if="step.kind === 'thinking'">
                        <div class="thinking-detail">{{ step.thinking }}</div>
                      </template>
                      <template v-else>
                        <div v-if="step.input" class="tool-detail-section">
                          <div class="tool-detail-title">输入参数</div>
                          <pre class="tool-detail-code">{{ formatJson(step.input) }}</pre>
                        </div>
                        <div v-if="step.output" class="tool-detail-section">
                          <div class="tool-detail-title">返回结果</div>
                          <pre class="tool-detail-code">{{ formatJson(step.output) }}</pre>
                        </div>
                      </template>
                    </div>
                  </div>
                </div>
              </div>

              <div
                v-if="msg.content"
                class="markdown-body"
                v-html="renderMarkdown(msg.content)"
              />
              <div v-else-if="msg.streaming && (!msg.steps || !msg.steps.length)" class="typing-dots">
                <span /><span /><span />
              </div>

              <div v-if="msg.actions && msg.actions.length" class="action-cards">
                <div v-for="act in msg.actions" :key="act.actionId" class="action-card">
                  <div class="action-header">
                    <span class="action-title">{{ act.title }}</span>
                    <el-tag
                      size="small"
                      effect="plain"
                      :type="act.status === 'CONFIRMED' ? 'success' : act.status === 'REJECTED' ? 'info' : 'warning'"
                    >
                      {{ act.status === 'CONFIRMED' ? '已执行' : act.status === 'REJECTED' ? '已取消' : '待确认' }}
                    </el-tag>
                  </div>
                  <div class="action-summary">{{ act.summary }}</div>
                  <div v-if="act.resultText" class="action-result">{{ act.resultText }}</div>
                  <div v-if="!act.status || act.status === 'PENDING'" class="action-buttons">
                    <el-button
                      type="primary"
                      size="small"
                      :loading="act.loading"
                      @click="enqueueActionConfirm(act)"
                    >
                      确认
                    </el-button>
                    <el-button
                      size="small"
                      :disabled="act.loading"
                      @click="handleRejectAction(act)"
                    >
                      取消
                    </el-button>
                  </div>
                </div>
              </div>

              <div v-if="!msg.streaming && msg.content" class="turn-meta assistant-meta">
                <span class="meta-time">{{ msg.createdAt }}</span>
                <button
                  type="button"
                  class="icon-btn"
                  title="复制回答"
                  @click="copyText(msg.content)"
                >
                  <el-icon><CopyDocument /></el-icon>
                </button>
              </div>
            </template>
          </div>
        </div>

        <button
          v-show="showScrollBottom"
          type="button"
          class="scroll-bottom-btn"
          aria-label="滚动到底部"
          @click="scrollToBottom(true)"
        >
          <el-icon><ArrowDown /></el-icon>
        </button>
      </div>

      <div class="composer-wrap">
        <div class="composer">
          <el-input
            v-model="inputText"
            type="textarea"
            :autosize="{ minRows: 1, maxRows: 5 }"
            resize="none"
            placeholder="输入指令或查询问题，Enter 发送，Shift+Enter 换行"
            @keydown.enter.exact.prevent="handleSend"
          />
          <el-button
            type="primary"
            circle
            class="send-btn"
            :loading="streaming"
            :disabled="!inputText.trim()"
            :icon="Top"
            @click="handleSend"
          />
        </div>
      </div>
    </section>

    <el-dialog
      v-model="confirmDialogVisible"
      title="确认执行"
      width="480px"
      append-to-body
      :close-on-click-modal="false"
      :close-on-press-escape="!confirmSubmitting"
      :show-close="!confirmSubmitting"
      @closed="handleConfirmDialogClosed"
    >
      <div v-if="activeConfirm" class="confirm-dialog">
        <div class="confirm-dialog-title">{{ activeConfirm.title }}</div>
        <div class="confirm-dialog-summary">{{ activeConfirm.summary }}</div>
        <dl v-if="activeConfirmFields.length" class="confirm-dialog-fields">
          <div v-for="field in activeConfirmFields" :key="field.key" class="confirm-dialog-field">
            <dt>{{ field.label }}</dt>
            <dd>{{ field.value }}</dd>
          </div>
        </dl>
      </div>
      <template #footer>
        <el-button :disabled="!activeConfirm || confirmSubmitting" @click="handleRejectActiveAction">取消</el-button>
        <el-button type="primary" :loading="confirmSubmitting" @click="handleConfirmActiveAction">确认执行</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, nextTick, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import {
  Plus,
  Delete,
  CopyDocument,
  CircleCheckFilled,
  Loading,
  ArrowDown,
  Tools,
  Opportunity,
  Top
} from '@element-plus/icons-vue'
import { renderMarkdown } from '@/utils/markdown'
import {
  getAgentStatus,
  getAgentSessions,
  getAgentSessionMessages,
  deleteAgentSession,
  confirmAgentAction,
  rejectAgentAction,
  streamAgentChat
} from '@/api/mes'
import type { AgentStatus, AgentSessionItem, AgentActionConfirm } from '@/types/mes'

withDefaults(defineProps<{
  compact?: boolean
}>(), {
  compact: false
})

const emit = defineEmits<{
  (e: 'status-change', status: AgentStatus | null): void
}>()

interface ExecutionStep {
  id: string
  kind: 'thinking' | 'tool'
  label: string
  status: 'RUNNING' | 'SUCCESS' | 'ERROR'
  thinking?: string
  input?: string
  output?: string
  expanded?: boolean
}

interface ChatActionCard extends AgentActionConfirm {
  loading?: boolean
}

interface ChatMessage {
  id: string
  role: 'user' | 'assistant'
  content: string
  createdAt: string
  streaming?: boolean
  steps?: ExecutionStep[]
  stepsExpanded?: boolean
  actions?: ChatActionCard[]
}

const toolLabels: Record<string, string> = {
  get_production_summary: '查询生产总览与综合良率',
  query_work_orders: '查询生产工单',
  query_exceptions_and_quality: '查询生产异常与质检记录',
  query_bom_and_route: '查询物料 BOM 与工艺路线',
  query_equipment_and_inventory: '查询设备状态与线边库存',
  trace_production: '执行正反向生产追溯',
  check_work_order_kitting: '执行工单 BOM 齐套检查',
  get_defect_pareto: '查询不良原因柏拉图统计',
  get_schedule_overview: '分析排产与工位负荷',
  get_equipment_oee: '分析设备 OEE 与停机原因',
  run_plant_inspection: '执行全厂智能巡检与归因',
  draft_work_order: '生成生产工单草稿',
  submit_work_report: '生成工序报工确认单',
  report_exception: '生成生产异常上报单',
  request_material_issue: '生成线边领料出库单'
}

const actionFieldLabels: Record<string, string> = {
  materialId: '物料 ID',
  planQty: '计划数量',
  workshopId: '车间 ID',
  routeId: '工艺路线 ID',
  priority: '优先级',
  remark: '备注',
  workOrderId: '工单 ID',
  qualifiedQty: '合格数量',
  unqualifiedQty: '不良数量',
  workHours: '工时（小时）',
  batchNo: '批次号',
  title: '异常标题',
  exceptionType: '异常类型',
  severity: '严重等级',
  description: '异常描述',
  qty: '领料数量',
  location: '库位'
}

const actionValueLabels: Record<string, Record<string, string>> = {
  priority: { '1': '高', '2': '中', '3': '低' },
  exceptionType: { EQUIPMENT: '设备', MATERIAL: '物料', QUALITY: '质量', PROCESS: '工艺' },
  severity: { LOW: '低', MEDIUM: '中', HIGH: '高', CRITICAL: '紧急' }
}

const gradientId = `mesAgentBg_${Math.random().toString(36).slice(2, 8)}`
const agentStatus = ref<AgentStatus | null>(null)
const sessions = ref<AgentSessionItem[]>([])
const currentSessionId = ref(createSessionId())
const messages = ref<ChatMessage[]>([])
const inputText = ref('')
const streaming = ref(false)
const messagesRef = ref<HTMLElement | null>(null)
const showScrollBottom = ref(false)
const activeConfirm = ref<ChatActionCard | null>(null)
const confirmDialogVisible = ref(false)
const confirmSubmitting = ref(false)
const confirmQueue: ChatActionCard[] = []

const activeConfirmFields = computed(() => {
  const payload = activeConfirm.value?.payload || {}
  return Object.entries(payload)
    .filter(([, value]) => value !== null && value !== undefined && value !== '')
    .map(([key, value]) => {
      const text = String(value)
      return {
        key,
        label: actionFieldLabels[key] || key,
        value: actionValueLabels[key]?.[text] ?? text
      }
    })
})

const quickPrompts = [
  '汇总当前生产工单进度和综合良率',
  '列出未关闭的生产异常和质检不合格记录',
  '检查当前故障设备和低于安全库存的物料'
]

function createSessionId() {
  return `s_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 8)}`
}

function formatNow() {
  const d = new Date()
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

function hasStepDetail(step: ExecutionStep): boolean {
  if (step.kind === 'thinking') {
    return Boolean(step.thinking && step.thinking.trim())
  }
  return Boolean((step.input && step.input.trim()) || (step.output && step.output.trim()))
}

function formatJson(raw?: string): string {
  if (!raw) return ''
  try {
    return JSON.stringify(JSON.parse(raw), null, 2)
  } catch {
    return raw
  }
}

async function copyText(text: string) {
  try {
    await navigator.clipboard.writeText(text)
    ElMessage.success('已复制')
  } catch {
    ElMessage.error('复制失败')
  }
}

async function loadMeta(autoSelectLatest = false) {
  try {
    const [statusRes, sessionRes] = await Promise.all([getAgentStatus(), getAgentSessions()])
    agentStatus.value = statusRes.data
    emit('status-change', agentStatus.value)
    sessions.value = sessionRes.data || []
    if (autoSelectLatest && sessions.value.length > 0 && messages.value.length === 0) {
      await selectSession(sessions.value[0].sessionId)
    }
  } catch {
    // 已有全局拦截提示
  }
}

function resetConfirmState() {
  confirmQueue.splice(0)
  activeConfirm.value = null
  confirmDialogVisible.value = false
  confirmSubmitting.value = false
}

function startNewSession() {
  currentSessionId.value = createSessionId()
  messages.value = []
  resetConfirmState()
}

async function selectSession(sessionId: string) {
  currentSessionId.value = sessionId
  resetConfirmState()
  try {
    const res = await getAgentSessionMessages(sessionId)
    const rawList = res.data || []
    const mapped: ChatMessage[] = rawList.map((item, idx) => {
      const rawSteps = Array.isArray(item.steps) ? (item.steps as Record<string, unknown>[]) : []
      const steps: ExecutionStep[] = rawSteps.map((s, sIdx) => {
        const kind = s.kind === 'thinking' ? 'thinking' : 'tool'
        const name = String(s.name || '')
        const label = kind === 'thinking'
          ? 'Thinking'
          : (toolLabels[name] ? `执行 ${toolLabels[name]}` : `执行 ${name}`)
        const st = String(s.status || 'SUCCESS')
        return {
          id: String(s.id || `s_${idx}_${sIdx}`),
          kind,
          label,
          status: st === 'ERROR' ? 'ERROR' : st === 'RUNNING' ? 'RUNNING' : 'SUCCESS',
          thinking: s.thinking ? String(s.thinking) : '',
          input: s.input ? String(s.input) : '',
          output: s.output ? String(s.output) : '',
          expanded: false
        }
      })
      const rawActions = Array.isArray(item.actions) ? (item.actions as ChatActionCard[]) : []
      return {
        id: String(item.id || `h_${idx}`),
        role: item.role === 'user' ? 'user' : 'assistant',
        content: String(item.content || ''),
        createdAt: String(item.createdAt || ''),
        streaming: false,
        steps,
        stepsExpanded: false,
        actions: rawActions
      }
    })
    const merged: ChatMessage[] = []
    for (const msg of mapped) {
      const prev = merged[merged.length - 1]
      if (msg.role === 'assistant' && prev && prev.role === 'assistant') {
        prev.steps = [...(prev.steps || []), ...(msg.steps || [])]
        prev.actions = [...(prev.actions || []), ...(msg.actions || [])]
        if (msg.content) {
          prev.content = prev.content ? `${prev.content}\n\n${msg.content}` : msg.content
        }
        if (msg.createdAt) {
          prev.createdAt = msg.createdAt
        }
      } else {
        merged.push(msg)
      }
    }
    messages.value = merged
    scrollToBottom()
  } catch {
    messages.value = []
  }
}

async function handleDeleteSession(sessionId: string) {
  await deleteAgentSession(sessionId)
  if (currentSessionId.value === sessionId) {
    startNewSession()
  }
  await loadMeta()
}

function handleScroll() {
  const el = messagesRef.value
  if (!el) return
  const distanceFromBottom = el.scrollHeight - el.scrollTop - el.clientHeight
  showScrollBottom.value = distanceFromBottom > 120
}

function scrollToBottom(smooth = false) {
  nextTick(() => {
    const el = messagesRef.value
    if (!el) return
    el.scrollTo({
      top: el.scrollHeight,
      behavior: smooth ? 'smooth' : 'auto'
    })
    showScrollBottom.value = false
  })
}

async function handleSend() {
  const text = inputText.value.trim()
  if (!text || streaming.value) return
  inputText.value = ''
  await sendMessage(text)
}

async function sendMessage(text: string) {
  if (streaming.value) return
  messages.value.push({
    id: `u_${Date.now()}`,
    role: 'user',
    content: text,
    createdAt: formatNow()
  })
  messages.value.push({
    id: `a_${Date.now()}`,
    role: 'assistant',
    content: '',
    createdAt: formatNow(),
    streaming: true,
    steps: [],
    stepsExpanded: true,
    actions: []
  })
  const assistantMsg = messages.value[messages.value.length - 1]
  scrollToBottom()

  streaming.value = true
  try {
    await streamAgentChat(currentSessionId.value, text, (event, data) => {
      if (event === 'thinking_start') {
        assistantMsg.steps?.push({
          id: String(data.stepId || `th_${Date.now()}_${assistantMsg.steps.length}`),
          kind: 'thinking',
          label: 'Thinking',
          status: 'RUNNING',
          thinking: '',
          expanded: false
        })
      } else if (event === 'thinking_delta' && typeof data.delta === 'string') {
        const stepId = String(data.stepId || '')
        const step = assistantMsg.steps?.find((s) => s.id === stepId)
        if (step) {
          step.thinking = (step.thinking || '') + data.delta
        }
      } else if (event === 'thinking_end') {
        const stepId = String(data.stepId || '')
        const step = assistantMsg.steps?.find((s) => s.id === stepId)
        if (step) {
          step.status = 'SUCCESS'
        }
      } else if (event === 'text_delta' && typeof data.delta === 'string') {
        assistantMsg.content += data.delta
      } else if (event === 'tool_start') {
        const name = String(data.name || '')
        const readable = toolLabels[name] ? `执行 ${toolLabels[name]}` : `执行 ${name}`
        assistantMsg.steps?.push({
          id: String(data.toolCallId || `tool_${Date.now()}`),
          kind: 'tool',
          label: readable,
          status: 'RUNNING',
          input: '',
          output: '',
          expanded: false
        })
      } else if (event === 'tool_input_delta' && typeof data.delta === 'string') {
        const step = assistantMsg.steps?.find((s) => s.id === String(data.toolCallId || ''))
        if (step) {
          step.input = (step.input || '') + data.delta
        }
      } else if (event === 'tool_result') {
        const step = assistantMsg.steps?.find((s) => s.id === String(data.toolCallId || ''))
        if (step) {
          step.status = String(data.status || 'SUCCESS') === 'ERROR' ? 'ERROR' : 'SUCCESS'
          if (typeof data.output === 'string') {
            step.output = data.output
          }
        }
      } else if (event === 'action_confirm') {
        const action: ChatActionCard = {
          actionId: String(data.actionId || ''),
          toolName: String(data.toolName || ''),
          title: String(data.title || ''),
          summary: String(data.summary || ''),
          payload: (data.payload as Record<string, unknown>) || {},
          status: 'PENDING'
        }
        if (!assistantMsg.actions?.some((item) => item.actionId === action.actionId)) {
          assistantMsg.actions?.push(action)
          enqueueActionConfirm(action)
        }
      } else if (event === 'error') {
        assistantMsg.content += (assistantMsg.content ? '\n\n' : '') + String(data.message || '调用失败')
      }
      if (!showScrollBottom.value) {
        scrollToBottom()
      }
    })
    await loadMeta()
  } catch (err) {
    assistantMsg.content = err instanceof Error ? err.message : '请求失败'
  } finally {
    assistantMsg.streaming = false
    assistantMsg.createdAt = formatNow()
    streaming.value = false
    scrollToBottom()
  }
}

function removeQueuedConfirm(actionId: string) {
  const index = confirmQueue.findIndex((item) => item.actionId === actionId)
  if (index >= 0) confirmQueue.splice(index, 1)
}

function shiftNextConfirm(): ChatActionCard | null {
  while (confirmQueue.length) {
    const next = confirmQueue.shift()
    if (next && (!next.status || next.status === 'PENDING')) {
      return next
    }
  }
  return null
}

function enqueueActionConfirm(act: ChatActionCard) {
  if (act.status && act.status !== 'PENDING') return
  if (activeConfirm.value?.actionId === act.actionId || confirmQueue.some((item) => item.actionId === act.actionId)) {
    return
  }
  if (activeConfirm.value || confirmDialogVisible.value) {
    confirmQueue.push(act)
    return
  }
  activeConfirm.value = act
  confirmDialogVisible.value = true
}

async function handleConfirmActiveAction() {
  const act = activeConfirm.value
  if (!act || confirmSubmitting.value) return
  if (act.status && act.status !== 'PENDING') {
    confirmDialogVisible.value = false
    return
  }
  confirmSubmitting.value = true
  act.loading = true
  try {
    const res = await confirmAgentAction(act.actionId)
    act.status = 'CONFIRMED'
    act.resultText = JSON.stringify(res.data?.result ?? res.data)
    ElMessage.success('操作已执行')
    confirmDialogVisible.value = false
  } catch {
    // 错误已由请求拦截器提示
  } finally {
    act.loading = false
    confirmSubmitting.value = false
  }
}

async function rejectAction(act: ChatActionCard): Promise<boolean> {
  if (act.loading) return false
  act.loading = true
  try {
    await rejectAgentAction(act.actionId)
    act.status = 'REJECTED'
    removeQueuedConfirm(act.actionId)
    ElMessage.info('操作已取消')
    if (activeConfirm.value?.actionId === act.actionId) {
      confirmDialogVisible.value = false
    }
    return true
  } catch {
    return false
  } finally {
    act.loading = false
  }
}

async function handleRejectAction(act: ChatActionCard) {
  if (confirmSubmitting.value && activeConfirm.value?.actionId === act.actionId) return
  await rejectAction(act)
}

async function handleRejectActiveAction() {
  const act = activeConfirm.value
  if (!act || confirmSubmitting.value) return
  if (act.status && act.status !== 'PENDING') {
    confirmDialogVisible.value = false
    return
  }
  confirmSubmitting.value = true
  try {
    await rejectAction(act)
  } finally {
    confirmSubmitting.value = false
  }
}

function handleConfirmDialogClosed() {
  activeConfirm.value = null
  const next = shiftNextConfirm()
  if (!next) return
  nextTick(() => {
    if (confirmDialogVisible.value) return
    activeConfirm.value = next
    confirmDialogVisible.value = true
  })
}

defineExpose({
  startNewSession,
  loadMeta
})

onMounted(() => loadMeta(true))
</script>

<style scoped>
.agent-layout {
  flex: 1;
  height: 100%;
  display: grid;
  grid-template-columns: 236px 1fr;
  gap: 16px;
  min-height: 0;
}

.agent-layout.is-compact {
  grid-template-columns: 1fr;
  gap: 0;
}

.session-panel {
  background: #ffffff;
  border: 1px solid #eceef2;
  border-radius: 12px;
  padding: 10px;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.session-list {
  flex: 1;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.session-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 9px 10px;
  border-radius: 8px;
  cursor: pointer;
  font-size: 13px;
  color: #3f4650;
  transition: background-color 0.15s;
}

.session-item:hover {
  background: #f5f6f8;
}

.session-item.active {
  background: #eef4ff;
  color: #1668dc;
  font-weight: 500;
}

.session-title {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.session-delete {
  opacity: 0;
  transition: opacity 0.15s;
}

.session-item:hover .session-delete {
  opacity: 1;
}

.chat-panel {
  background: #ffffff;
  border: 1px solid #eceef2;
  border-radius: 12px;
  display: flex;
  flex-direction: column;
  min-height: 0;
  height: 100%;
  position: relative;
  overflow: hidden;
}

.agent-layout.is-compact .chat-panel {
  border: none;
  border-radius: 0;
}

.compact-toolbar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 16px;
  border-bottom: 1px solid #f0f1f4;
  background: #fafafa;
}

.compact-session-select {
  flex: 1;
}

.message-viewport {
  flex: 1;
  overflow-y: auto;
  padding: 24px 28px 16px;
  position: relative;
}

.agent-layout.is-compact .message-viewport {
  padding: 16px;
}

.message-column {
  max-width: 880px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.quick-prompts {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  padding-top: 24px;
}

.prompt-chip {
  appearance: none;
  border: 1px solid #e5e7eb;
  background: #fafafa;
  color: #374151;
  font-size: 13px;
  padding: 8px 14px;
  border-radius: 999px;
  cursor: pointer;
  transition: border-color 0.15s, background-color 0.15s, color 0.15s;
}

.prompt-chip:hover {
  border-color: #1668dc;
  background: #f0f6ff;
  color: #1668dc;
}

.turn-block {
  display: flex;
  flex-direction: column;
}

.turn-block.user {
  align-items: flex-end;
}

.turn-block.assistant {
  align-items: flex-start;
}

.user-bubble {
  max-width: 78%;
  padding: 11px 16px;
  border-radius: 12px;
  background: #f3f3f1;
  color: #1f2329;
  font-size: 14px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
}

.turn-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 6px;
  color: #9ca3af;
  font-size: 12px;
}

.icon-btn {
  border: none;
  background: transparent;
  color: #9ca3af;
  cursor: pointer;
  padding: 2px 4px;
  border-radius: 4px;
  display: inline-flex;
  align-items: center;
}

.icon-btn:hover {
  color: #4b5563;
  background: #f3f4f6;
}

.assistant-header {
  display: flex;
  align-items: center;
  gap: 9px;
  margin-bottom: 10px;
}

.assistant-avatar {
  width: 30px;
  height: 30px;
  border-radius: 9px;
  display: inline-grid;
  place-items: center;
  flex-shrink: 0;
  box-shadow: 0 2px 6px rgba(29, 78, 216, 0.22);
}

.assistant-name {
  font-size: 14px;
  font-weight: 650;
  letter-spacing: 0.02em;
  color: #0f172a;
}

.steps-box {
  margin-bottom: 14px;
  width: 100%;
}

.steps-toggle {
  appearance: none;
  border: none;
  background: transparent;
  padding: 4px 0;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #6b7280;
  cursor: pointer;
}

.steps-toggle:hover {
  color: #374151;
}

.step-status-icon {
  font-size: 15px;
}

.step-status-icon.is-done {
  color: #22c55e;
}

.step-status-icon.is-loading {
  color: #2563eb;
  animation: spin 1.1s linear infinite;
}

.chevron {
  font-size: 12px;
  transition: transform 0.2s;
  transform: rotate(-90deg);
}

.chevron.expanded {
  transform: rotate(0deg);
}

.steps-timeline {
  margin-top: 6px;
  padding-left: 6px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.step-card {
  display: flex;
  flex-direction: column;
}

.step-item-btn {
  appearance: none;
  border: none;
  background: transparent;
  padding: 5px 8px;
  margin-left: -8px;
  border-radius: 6px;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #6b7280;
  text-align: left;
  width: fit-content;
  max-width: 100%;
  cursor: default;
  transition: background-color 0.15s, color 0.15s;
}

.step-card.expandable .step-item-btn {
  cursor: pointer;
}

.step-card.expandable .step-item-btn:hover {
  background: #f5f6f8;
  color: #1f2329;
}

.step-item-icon {
  font-size: 14px;
  color: #9ca3af;
  flex-shrink: 0;
}

.step-chevron {
  font-size: 12px;
  color: #9ca3af;
  transition: transform 0.18s;
  transform: rotate(-90deg);
}

.step-chevron.expanded {
  transform: rotate(0deg);
}

.step-detail {
  margin: 4px 0 8px 20px;
  padding: 10px 12px;
  border-left: 2px solid #e5e7eb;
  background: #f9fafb;
  border-radius: 0 8px 8px 0;
  font-size: 12.5px;
  max-width: 100%;
}

.thinking-detail {
  color: #4b5563;
  line-height: 1.65;
  white-space: pre-wrap;
  word-break: break-word;
  max-height: 260px;
  overflow-y: auto;
}

.tool-detail-section + .tool-detail-section {
  margin-top: 8px;
}

.tool-detail-title {
  font-size: 11.5px;
  font-weight: 600;
  color: #6b7280;
  margin-bottom: 4px;
}

.tool-detail-code {
  margin: 0;
  padding: 8px 10px;
  background: #ffffff;
  border: 1px solid #eceef2;
  border-radius: 6px;
  color: #1f2937;
  font-size: 12px;
  line-height: 1.5;
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  white-space: pre-wrap;
  word-break: break-all;
  max-height: 240px;
  overflow: auto;
}

.step-badge {
  font-size: 11px;
  padding: 1px 6px;
  border-radius: 999px;
}

.step-badge.running {
  background: #eff6ff;
  color: #2563eb;
}

.step-badge.error {
  background: #fef2f2;
  color: #dc2626;
}

.markdown-body {
  width: 100%;
  color: #1f2329;
  font-size: 14px;
  line-height: 1.75;
  word-break: break-word;
}

.markdown-body :deep(h1),
.markdown-body :deep(h2),
.markdown-body :deep(h3) {
  font-weight: 600;
  color: #111827;
  margin: 16px 0 8px;
  line-height: 1.4;
}

.markdown-body :deep(h1) {
  font-size: 17px;
}

.markdown-body :deep(h2) {
  font-size: 15px;
}

.markdown-body :deep(h3) {
  font-size: 14px;
}

.markdown-body :deep(p) {
  margin: 0 0 10px;
}

.markdown-body :deep(ul),
.markdown-body :deep(ol) {
  margin: 6px 0 12px;
  padding-left: 20px;
}

.markdown-body :deep(li) {
  margin: 4px 0;
}

.markdown-body :deep(strong) {
  font-weight: 600;
  color: #111827;
}

.markdown-body :deep(code) {
  background: #f3f4f6;
  color: #c7254e;
  padding: 1px 5px;
  border-radius: 4px;
  font-size: 12.5px;
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
}

.markdown-body :deep(pre) {
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  padding: 12px 14px;
  overflow-x: auto;
  margin: 10px 0;
}

.markdown-body :deep(pre code) {
  background: transparent;
  color: #1f2937;
  padding: 0;
}

.markdown-body :deep(.md-table-wrap) {
  width: 100%;
  overflow-x: auto;
  margin: 12px 0 16px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}

.markdown-body :deep(table) {
  width: 100%;
  border-collapse: collapse;
  font-size: 13.5px;
  text-align: left;
}

.markdown-body :deep(thead) {
  background: #fafafa;
}

.markdown-body :deep(th) {
  font-weight: 600;
  color: #111827;
  padding: 10px 14px;
  border-bottom: 1px solid #e5e7eb;
  white-space: nowrap;
}

.markdown-body :deep(td) {
  padding: 10px 14px;
  border-bottom: 1px solid #f0f1f4;
  color: #374151;
  vertical-align: top;
}

.markdown-body :deep(tbody tr:last-child td) {
  border-bottom: none;
}

.markdown-body :deep(tbody tr:hover) {
  background: #fafbfc;
}

.typing-dots {
  display: inline-flex;
  gap: 5px;
  padding: 6px 0;
}

.typing-dots span {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #9ca3af;
  animation: pulse 1.2s infinite ease-in-out;
}

.typing-dots span:nth-child(2) {
  animation-delay: 0.2s;
}

.typing-dots span:nth-child(3) {
  animation-delay: 0.4s;
}

.action-cards {
  margin-top: 12px;
  width: 100%;
  max-width: 520px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.action-card {
  border: 1px solid #e5e7eb;
  border-radius: 10px;
  padding: 12px 14px;
  background: #fafafa;
}

.action-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 600;
  font-size: 13.5px;
  margin-bottom: 6px;
}

.action-summary {
  font-size: 13px;
  color: #4b5563;
  margin-bottom: 10px;
}

.action-result {
  font-size: 12px;
  color: #16a34a;
  margin-bottom: 8px;
  word-break: break-all;
}

.action-buttons {
  display: flex;
  gap: 8px;
}

.confirm-dialog-title {
  font-size: 15px;
  font-weight: 600;
  color: #111827;
  margin-bottom: 6px;
}

.confirm-dialog-summary {
  font-size: 13px;
  color: #4b5563;
  margin-bottom: 14px;
}

.confirm-dialog-fields {
  margin: 0;
  border-top: 1px solid #eef0f3;
}

.confirm-dialog-field {
  display: grid;
  grid-template-columns: 96px 1fr;
  gap: 12px;
  padding: 8px 0;
  border-bottom: 1px solid #eef0f3;
  font-size: 13px;
}

.confirm-dialog-field dt {
  color: #6b7280;
}

.confirm-dialog-field dd {
  margin: 0;
  color: #1f2937;
  word-break: break-word;
}

.scroll-bottom-btn {
  position: sticky;
  bottom: 12px;
  left: 50%;
  transform: translateX(-50%);
  width: 34px;
  height: 34px;
  border-radius: 50%;
  border: 1px solid #e5e7eb;
  background: #ffffff;
  color: #4b5563;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  cursor: pointer;
  display: inline-grid;
  place-items: center;
  z-index: 5;
}

.scroll-bottom-btn:hover {
  background: #f9fafb;
  color: #111827;
}

.composer-wrap {
  padding: 12px 24px 16px;
  border-top: 1px solid #f0f1f4;
  background: #ffffff;
}

.agent-layout.is-compact .composer-wrap {
  padding: 10px 14px 14px;
}

.composer {
  max-width: 880px;
  margin: 0 auto;
  display: flex;
  align-items: flex-end;
  gap: 10px;
  border: 1px solid #e5e7eb;
  border-radius: 12px;
  padding: 8px 10px 8px 12px;
  background: #fafafa;
  transition: border-color 0.15s, background-color 0.15s;
}

.composer:focus-within {
  border-color: #2563eb;
  background: #ffffff;
}

.composer :deep(.el-textarea__inner),
.composer :deep(.el-textarea__inner:hover),
.composer :deep(.el-textarea__inner:focus) {
  border: none !important;
  box-shadow: none !important;
  outline: none !important;
  background: transparent !important;
  padding: 5px 4px;
  font-size: 14px;
  line-height: 1.5;
}

.send-btn {
  width: 34px;
  height: 34px;
  padding: 0 !important;
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.send-btn :deep(.el-icon) {
  margin: 0 !important;
  font-size: 16px;
}

@keyframes spin {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(360deg);
  }
}

@keyframes pulse {
  0%, 80%, 100% {
    opacity: 0.3;
  }
  40% {
    opacity: 1;
  }
}
</style>
