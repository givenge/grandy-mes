<template>
  <header class="page-heading">
    <div>
      <h1 class="page-heading__title">{{ title }}</h1>
    </div>
    <div v-if="$slots.default" class="page-heading__actions">
      <slot />
    </div>
  </header>
</template>

<script setup lang="ts">
defineProps<{ title: string }>()
</script>

<style scoped>
.page-heading__actions {
  display: flex;
  flex: 0 0 auto;
  align-items: center;
  gap: var(--spacing-2);
}
</style>
