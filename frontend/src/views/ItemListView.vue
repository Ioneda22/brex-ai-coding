<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { ApiError, ITEM_STATUSES, deleteItem, listItems } from '@/api'
import type { Item, ItemStatus, Page } from '@/api'
import EmptyState from '@/components/EmptyState.vue'
import ErrorState from '@/components/ErrorState.vue'
import LoadingState from '@/components/LoadingState.vue'
import StatusBadge from '@/components/StatusBadge.vue'

const PAGE_SIZE = 10

const result = ref<Page<Item> | null>(null)
const loading = ref(false)
const error = ref<string | null>(null)
const status = ref<ItemStatus | ''>('')
const page = ref(0)
const deletingId = ref<number | null>(null)

const items = computed(() => result.value?.content ?? [])
const totalPages = computed(() => Math.max(result.value?.totalPages ?? 0, 1))
const totalElements = computed(() => result.value?.totalElements ?? 0)
const isFiltered = computed(() => status.value !== '')
const hasPrevious = computed(() => page.value > 0)
const hasNext = computed(() => page.value + 1 < totalPages.value)

async function load() {
  loading.value = true
  error.value = null
  try {
    result.value = await listItems({
      status: status.value === '' ? null : status.value,
      page: page.value,
      size: PAGE_SIZE,
    })
  } catch (caught) {
    result.value = null
    error.value = caught instanceof ApiError ? caught.message : 'Unexpected error while loading items.'
  } finally {
    loading.value = false
  }
}

async function remove(item: Item) {
  deletingId.value = item.id
  error.value = null
  try {
    await deleteItem(item.id)
    // Stepping back keeps the user on a page that still exists after the last row goes.
    if (items.value.length === 1 && hasPrevious.value) {
      page.value -= 1
      return
    }
    await load()
  } catch (caught) {
    error.value = caught instanceof ApiError ? caught.message : 'Unexpected error while deleting the item.'
  } finally {
    deletingId.value = null
  }
}

function formatDate(value: string): string {
  const parsed = new Date(value)
  return Number.isNaN(parsed.getTime()) ? value : parsed.toLocaleDateString()
}

watch(status, () => {
  // A new filter invalidates the current offset.
  if (page.value === 0) {
    void load()
  } else {
    page.value = 0
  }
})

watch(page, () => void load())

onMounted(load)
</script>

<template>
  <section>
    <div class="flex flex-wrap items-end justify-between gap-4">
      <div>
        <h1 class="text-2xl font-semibold tracking-tight">Items</h1>
        <p class="mt-1 text-sm text-slate-500">
          {{ totalElements }} {{ totalElements === 1 ? 'item' : 'items' }}
        </p>
      </div>

      <div class="flex items-end gap-3">
        <label class="flex flex-col gap-1 text-sm">
          <span class="font-medium text-slate-700">Status</span>
          <select
            v-model="status"
            class="rounded-md border border-slate-300 bg-white px-3 py-2 text-sm shadow-sm"
            data-testid="status-filter"
          >
            <option value="">All</option>
            <option v-for="option in ITEM_STATUSES" :key="option" :value="option">
              {{ option }}
            </option>
          </select>
        </label>

        <RouterLink
          :to="{ name: 'item-create' }"
          class="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-700"
          data-testid="new-item-link"
        >
          New item
        </RouterLink>
      </div>
    </div>

    <div class="mt-6">
      <LoadingState v-if="loading" label="Loading items…" />

      <ErrorState v-else-if="error" :message="error" @retry="load" />

      <EmptyState
        v-else-if="items.length === 0"
        :title="isFiltered ? 'No items with this status' : 'No items yet'"
        :description="
          isFiltered
            ? 'Try a different status, or clear the filter to see everything.'
            : 'Create the first item to get started.'
        "
      >
        <template #action>
          <RouterLink
            :to="{ name: 'item-create' }"
            class="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-700"
          >
            New item
          </RouterLink>
        </template>
      </EmptyState>

      <div v-else class="overflow-hidden rounded-lg border border-slate-200 bg-white">
        <table class="w-full text-left text-sm" data-testid="item-table">
          <thead class="border-b border-slate-200 bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
            <tr>
              <th scope="col" class="px-4 py-3 font-medium">Name</th>
              <th scope="col" class="px-4 py-3 font-medium">Description</th>
              <th scope="col" class="px-4 py-3 font-medium">Status</th>
              <th scope="col" class="px-4 py-3 font-medium">Created</th>
              <th scope="col" class="px-4 py-3 font-medium text-right">Actions</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <tr v-for="item in items" :key="item.id" data-testid="item-row">
              <td class="px-4 py-3 font-medium text-slate-900">{{ item.name }}</td>
              <td class="max-w-sm truncate px-4 py-3 text-slate-600">
                {{ item.description || '—' }}
              </td>
              <td class="px-4 py-3"><StatusBadge :status="item.status" /></td>
              <td class="px-4 py-3 text-slate-500">{{ formatDate(item.createdAt) }}</td>
              <td class="px-4 py-3 text-right whitespace-nowrap">
                <RouterLink
                  :to="{ name: 'item-edit', params: { id: item.id } }"
                  class="font-medium text-slate-700 hover:text-slate-900"
                >
                  Edit
                </RouterLink>
                <button
                  type="button"
                  class="ml-4 font-medium text-red-700 hover:text-red-900 disabled:opacity-50"
                  :disabled="deletingId === item.id"
                  data-testid="delete-button"
                  @click="remove(item)"
                >
                  {{ deletingId === item.id ? 'Deleting…' : 'Delete' }}
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <nav
      v-if="!loading && !error && items.length > 0"
      class="mt-4 flex items-center justify-between text-sm"
      aria-label="Pagination"
    >
      <span class="text-slate-500" data-testid="page-indicator">
        Page {{ page + 1 }} of {{ totalPages }}
      </span>
      <div class="flex gap-2">
        <button
          type="button"
          class="rounded-md border border-slate-300 bg-white px-3 py-2 font-medium disabled:opacity-40"
          :disabled="!hasPrevious"
          data-testid="previous-page"
          @click="page -= 1"
        >
          Previous
        </button>
        <button
          type="button"
          class="rounded-md border border-slate-300 bg-white px-3 py-2 font-medium disabled:opacity-40"
          :disabled="!hasNext"
          data-testid="next-page"
          @click="page += 1"
        >
          Next
        </button>
      </div>
    </nav>
  </section>
</template>
