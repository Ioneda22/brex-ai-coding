<script setup lang="ts">
withDefaults(defineProps<{ label?: string }>(), { label: 'Loading…' })
</script>

<template>
  <div
    class="flex items-center justify-center gap-3 rounded-lg border border-slate-200 bg-white px-6 py-12 text-slate-500"
    role="status"
    aria-live="polite"
    data-testid="loading-state"
  >
    <span class="size-4 animate-spin rounded-full border-2 border-slate-300 border-t-slate-600" />
    <span class="text-sm">{{ label }}</span>
  </div>
</template>
