import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'Login',
      component: () => import('../views/LoginView.vue'),
    },
    {
      path: '/',
      component: () => import('../views/LayoutView.vue'),
      redirect: '/dashboard',
      children: [
        { path: 'dashboard', name: 'Dashboard', component: () => import('../views/DashboardView.vue') },
        { path: 'products', name: 'Products', component: () => import('../views/ProductsView.vue') },
        { path: 'devices', name: 'Devices', component: () => import('../views/DevicesView.vue') },
        { path: 'telemetry', name: 'Telemetry', component: () => import('../views/TelemetryView.vue') },
        { path: 'alerts', name: 'Alerts', component: () => import('../views/AlertsView.vue') },
      ],
    },
  ],
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (to.path !== '/login' && !auth.isLoggedIn) {
    return '/login'
  }
  return true
})

export default router
