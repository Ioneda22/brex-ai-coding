import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: { name: 'items' } },
    {
      path: '/items',
      name: 'items',
      component: () => import('@/views/ItemListView.vue'),
    },
    {
      path: '/items/new',
      name: 'item-create',
      component: () => import('@/views/ItemFormView.vue'),
    },
    {
      path: '/items/:id/edit',
      name: 'item-edit',
      component: () => import('@/views/ItemFormView.vue'),
      props: true,
    },
  ],
})

export default router
