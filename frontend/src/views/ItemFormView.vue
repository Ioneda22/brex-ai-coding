<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ApiError, ITEM_STATUSES, createItem, getItem, updateItem } from '@/api'
import type { ItemStatus } from '@/api'
import EmptyState from '@/components/EmptyState.vue'
import ErrorState from '@/components/ErrorState.vue'
import LoadingState from '@/components/LoadingState.vue'

const route = useRoute()
const router = useRouter()

const itemId = computed(() => {
  const raw = route.params.id
  const parsed = Number(Array.isArray(raw) ? raw[0] : raw)
  return Number.isFinite(parsed) && parsed > 0 ? parsed : null
})
const isEdit = computed(() => itemId.value !== null)

const form = reactive({
  name: '',
  description: '',
  status: 'DRAFT' as ItemStatus,
})

const loading = ref(false)
const saving = ref(false)
const loadError = ref<string | null>(null)
const notFound = ref(false)
const submitError = ref<string | null>(null)
const fieldErrors = ref<Record<string, string>>({})

async function load() {
  if (!isEdit.value) {
    return
  }
  loading.value = true
  loadError.value = null
  notFound.value = false
  try {
    const item = await getItem(itemId.value as number)
    form.name = item.name
    form.description = item.description ?? ''
    form.status = item.status
  } catch (caught) {
    if (caught instanceof ApiError && caught.status === 404) {
      notFound.value = true
    } else {
      loadError.value =
        caught instanceof ApiError ? caught.message : 'Unexpected error while loading the item.'
    }
  } finally {
    loading.value = false
  }
}

async function submit() {
  saving.value = true
  submitError.value = null
  fieldErrors.value = {}
  const payload = {
    name: form.name.trim(),
    description: form.description.trim() === '' ? null : form.description.trim(),
    status: form.status,
  }
  try {
    if (isEdit.value) {
      await updateItem(itemId.value as number, payload)
    } else {
      await createItem(payload)
    }
    await router.push({ name: 'items' })
  } catch (caught) {
    if (caught instanceof ApiError) {
      submitError.value = caught.message
      fieldErrors.value = caught.fieldErrors()
    } else {
      submitError.value = 'Unexpected error while saving the item.'
    }
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="mx-auto max-w-xl">
    <h1 class="text-2xl font-semibold tracking-tight">
      {{ isEdit ? 'Edit item' : 'New item' }}
    </h1>

    <div class="mt-6">
      <LoadingState v-if="loading" label="Loading item…" />

      <ErrorState v-else-if="loadError" :message="loadError" @retry="load" />

      <EmptyState
        v-else-if="notFound"
        title="Item not found"
        description="It may have been deleted by someone else."
      >
        <template #action>
          <RouterLink
            :to="{ name: 'items' }"
            class="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-700"
          >
            Back to items
          </RouterLink>
        </template>
      </EmptyState>

      <form
        v-else
        class="space-y-5 rounded-lg border border-slate-200 bg-white p-6"
        data-testid="item-form"
        @submit.prevent="submit"
      >
        <p
          v-if="submitError"
          class="rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-800"
          role="alert"
          data-testid="submit-error"
        >
          {{ submitError }}
        </p>

        <div>
          <label for="name" class="block text-sm font-medium text-slate-700">Name</label>
          <input
            id="name"
            v-model="form.name"
            type="text"
            required
            maxlength="120"
            class="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm shadow-sm"
          />
          <p v-if="fieldErrors.name" class="mt-1 text-sm text-red-700">{{ fieldErrors.name }}</p>
        </div>

        <div>
          <label for="description" class="block text-sm font-medium text-slate-700">Description</label>
          <textarea
            id="description"
            v-model="form.description"
            rows="4"
            maxlength="2000"
            class="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm shadow-sm"
          />
          <p v-if="fieldErrors.description" class="mt-1 text-sm text-red-700">
            {{ fieldErrors.description }}
          </p>
        </div>

        <div>
          <label for="status" class="block text-sm font-medium text-slate-700">Status</label>
          <select
            id="status"
            v-model="form.status"
            class="mt-1 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm shadow-sm"
          >
            <option v-for="option in ITEM_STATUSES" :key="option" :value="option">
              {{ option }}
            </option>
          </select>
          <p v-if="fieldErrors.status" class="mt-1 text-sm text-red-700">{{ fieldErrors.status }}</p>
        </div>

        <div class="flex justify-end gap-3 pt-2">
          <RouterLink
            :to="{ name: 'items' }"
            class="rounded-md border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            Cancel
          </RouterLink>
          <button
            type="submit"
            class="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-700 disabled:opacity-50"
            :disabled="saving"
            data-testid="submit-button"
          >
            {{ saving ? 'Saving…' : 'Save' }}
          </button>
        </div>
      </form>
    </div>
  </section>
</template>
