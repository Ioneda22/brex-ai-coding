import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { ApiError } from '@/api'
import type { Item, Page } from '@/api'
import ItemListView from './ItemListView.vue'

vi.mock('@/api/items', () => ({
  listItems: vi.fn(),
  deleteItem: vi.fn(),
  getItem: vi.fn(),
  createItem: vi.fn(),
  updateItem: vi.fn(),
}))

const { listItems, deleteItem } = await import('@/api/items')
const listItemsMock = vi.mocked(listItems)
const deleteItemMock = vi.mocked(deleteItem)

function item(overrides: Partial<Item> = {}): Item {
  return {
    id: 1,
    name: 'First item',
    description: 'A description',
    status: 'ACTIVE',
    createdAt: '2026-01-15T10:00:00Z',
    updatedAt: '2026-01-15T10:00:00Z',
    ...overrides,
  }
}

function page(content: Item[], overrides: Partial<Page<Item>> = {}): Page<Item> {
  return {
    content,
    page: 0,
    size: 10,
    totalElements: content.length,
    totalPages: content.length === 0 ? 0 : 1,
    ...overrides,
  }
}

function renderView() {
  return mount(ItemListView, {
    global: {
      stubs: { RouterLink: { template: '<a><slot /></a>' } },
    },
  })
}

describe('ItemListView', () => {
  beforeEach(() => {
    listItemsMock.mockReset()
    deleteItemMock.mockReset()
  })

  it('shouldShowLoadingStateWhileFetching', async () => {
    listItemsMock.mockReturnValue(new Promise(() => {}))

    const wrapper = renderView()
    await flushPromises()

    expect(wrapper.find('[data-testid="loading-state"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="item-table"]').exists()).toBe(false)
  })

  it('shouldRenderOneRowPerItem', async () => {
    listItemsMock.mockResolvedValue(page([item(), item({ id: 2, name: 'Second item' })]))

    const wrapper = renderView()
    await flushPromises()

    const rows = wrapper.findAll('[data-testid="item-row"]')
    expect(rows).toHaveLength(2)
    expect(rows[0].text()).toContain('First item')
    expect(rows[1].text()).toContain('Second item')
    expect(wrapper.find('[data-testid="empty-state"]').exists()).toBe(false)
    expect(wrapper.find('[data-testid="error-state"]').exists()).toBe(false)
  })

  it('shouldShowEmptyStateWhenThereAreNoItems', async () => {
    listItemsMock.mockResolvedValue(page([]))

    const wrapper = renderView()
    await flushPromises()

    const empty = wrapper.find('[data-testid="empty-state"]')
    expect(empty.exists()).toBe(true)
    expect(empty.text()).toContain('No items yet')
    expect(wrapper.find('[data-testid="item-table"]').exists()).toBe(false)
  })

  it('shouldExplainTheEmptyResultWhenAStatusFilterIsApplied', async () => {
    listItemsMock.mockResolvedValue(page([]))

    const wrapper = renderView()
    await flushPromises()
    await wrapper.find('[data-testid="status-filter"]').setValue('ARCHIVED')
    await flushPromises()

    expect(wrapper.find('[data-testid="empty-state"]').text()).toContain('No items with this status')
  })

  it('shouldShowErrorStateWhenTheRequestFails', async () => {
    listItemsMock.mockRejectedValue(new ApiError('Could not reach the server.', 0, null))

    const wrapper = renderView()
    await flushPromises()

    const error = wrapper.find('[data-testid="error-state"]')
    expect(error.exists()).toBe(true)
    expect(error.text()).toContain('Could not reach the server.')
    expect(wrapper.find('[data-testid="item-table"]').exists()).toBe(false)
  })

  it('shouldReloadTheListWhenRetryIsClicked', async () => {
    listItemsMock.mockRejectedValueOnce(new ApiError('Boom', 500, null))
    listItemsMock.mockResolvedValueOnce(page([item()]))

    const wrapper = renderView()
    await flushPromises()
    await wrapper.find('[data-testid="retry-button"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-testid="error-state"]').exists()).toBe(false)
    expect(wrapper.findAll('[data-testid="item-row"]')).toHaveLength(1)
  })

  it('shouldRequestTheSelectedStatusAndResetToTheFirstPage', async () => {
    listItemsMock.mockResolvedValue(page([item()], { totalPages: 3, totalElements: 25 }))

    const wrapper = renderView()
    await flushPromises()
    await wrapper.find('[data-testid="next-page"]').trigger('click')
    await flushPromises()
    await wrapper.find('[data-testid="status-filter"]').setValue('DRAFT')
    await flushPromises()

    expect(listItemsMock).toHaveBeenLastCalledWith({ status: 'DRAFT', page: 0, size: 10 })
    expect(wrapper.find('[data-testid="page-indicator"]').text()).toContain('Page 1 of 3')
  })

  it('shouldDisablePaginationButtonsAtTheBoundaries', async () => {
    listItemsMock.mockResolvedValue(page([item()], { totalPages: 2, totalElements: 11 }))

    const wrapper = renderView()
    await flushPromises()

    expect(wrapper.find('[data-testid="previous-page"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-testid="next-page"]').attributes('disabled')).toBeUndefined()

    await wrapper.find('[data-testid="next-page"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-testid="previous-page"]').attributes('disabled')).toBeUndefined()
    expect(wrapper.find('[data-testid="next-page"]').attributes('disabled')).toBeDefined()
  })

  it('shouldReloadAfterDeletingAnItem', async () => {
    listItemsMock.mockResolvedValue(page([item(), item({ id: 2, name: 'Second item' })]))
    deleteItemMock.mockResolvedValue(undefined)

    const wrapper = renderView()
    await flushPromises()
    await wrapper.findAll('[data-testid="delete-button"]')[0].trigger('click')
    await flushPromises()

    expect(deleteItemMock).toHaveBeenCalledWith(1)
    expect(listItemsMock).toHaveBeenCalledTimes(2)
  })

  it('shouldKeepTheListVisibleAndReportAFailedDelete', async () => {
    listItemsMock.mockResolvedValue(page([item()]))
    deleteItemMock.mockRejectedValue(new ApiError('Item not found', 404, null))

    const wrapper = renderView()
    await flushPromises()
    await wrapper.find('[data-testid="delete-button"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-testid="error-state"]').text()).toContain('Item not found')
  })
})
