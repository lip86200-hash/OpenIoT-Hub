import { defineStore } from 'pinia'
import http from '../api/http'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('openiot_token') || '',
    username: localStorage.getItem('openiot_user') || '',
  }),
  getters: {
    isLoggedIn: (state) => Boolean(state.token),
  },
  actions: {
    async login(username: string, password: string) {
      const data: any = await http.post('/auth/login', { username, password })
      this.token = data.token
      this.username = data.username
      localStorage.setItem('openiot_token', data.token)
      localStorage.setItem('openiot_user', data.username)
    },
    logout() {
      this.token = ''
      this.username = ''
      localStorage.removeItem('openiot_token')
      localStorage.removeItem('openiot_user')
    },
  },
})
