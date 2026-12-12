<script setup lang="ts">
defineProps<{ message: string }>()
defineEmits<{ retry: [] }>()
</script>

<template>
  <div
    class="rounded-lg border border-red-200 bg-red-50 px-6 py-8 text-center"
    role="alert"
    data-testid="error-state"
  >
    <p class="text-sm font-medium text-red-800">Something went wrong</p>
    <p class="mt-1 text-sm text-red-700">{{ message }}</p>
    <button
      type="button"
      class="mt-4 rounded-md border border-red-300 bg-white px-3 py-2 text-sm font-medium text-red-800 hover:bg-red-100"
      data-testid="retry-button"
      @click="$emit('retry')"
    >
      Try again
    </button>
  </div>
</template>
