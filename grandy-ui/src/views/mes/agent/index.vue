<template>
  <div class="mes-agent-page">
    <PageHeading title="AI 智能助手">
      <template #actions>
        <el-tag :type="agentStatus?.configured ? 'success' : 'warning'" effect="plain" round>
          {{ agentStatus?.configured ? agentStatus.modelName : '未配置模型密钥' }}
        </el-tag>
        <el-button type="primary" :icon="Plus" @click="chatRef?.startNewSession()">新会话</el-button>
      </template>
    </PageHeading>

    <MesAgentChat ref="chatRef" @status-change="agentStatus = $event" />
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import PageHeading from '@/components/PageHeading.vue'
import MesAgentChat from '@/components/MesAgentChat.vue'
import type { AgentStatus } from '@/types/mes'

const chatRef = ref<InstanceType<typeof MesAgentChat> | null>(null)
const agentStatus = ref<AgentStatus | null>(null)
</script>

<style scoped>
.mes-agent-page {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 120px);
}
</style>
