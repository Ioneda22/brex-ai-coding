<script setup lang="ts">
import { computed } from 'vue'
import type { ItemStatus } from '@/api'

const props = defineProps<{ status: ItemStatus }>()

const classes: Record<ItemStatus, string> = {
  DRAFT: 'bg-slate-100 text-slate-700 ring-slate-200',
  ACTIVE: 'bg-emerald-50 text-emerald-700 ring-emerald-200',
  ARCHIVED: 'bg-amber-50 text-amber-700 ring-amber-200',
}

const badgeClass = computed(() => classes[props.status])
</script>

<template>
  <span
    class="inline-flex items-center rounded-full px-2 py-0.5 text-xs font-medium ring-1 ring-inset"
    :class="badgeClass"
  >
    {{ status }}
  </span>
</template>
