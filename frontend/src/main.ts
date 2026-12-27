import { createApp } from 'vue'
import { createPinia } from 'pinia'

import App from './App.vue'
import { setAuthTokenProvider, setUnauthorizedHandler } from './api/client'
import router from './router'
import { useAuthStore } from './stores/auth'
import './assets/main.css'

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)

const authStore = useAuthStore(pinia)
setAuthTokenProvider(() => authStore.getBasicToken())
setUnauthorizedHandler(() => authStore.handleUnauthorized())

app.use(router)

app.mount('#app')
