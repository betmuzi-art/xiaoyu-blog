import { createApp } from 'vue'
import { createPinia } from 'pinia'
import router from './router'
import App from './App.vue'
import './assets/main.css'
import './assets/admin-common.css'
import { useSiteConfigStore } from './stores/siteConfig'
import { useThemeStore } from './stores/theme'
import { installElementPlus } from './plugins/element-plus'

const app = createApp(App)

const pinia = createPinia()
app.use(pinia)

installElementPlus(app)

const themeStore = useThemeStore(pinia)
themeStore.initTheme()

app.use(router)

const siteConfigStore = useSiteConfigStore(pinia)
siteConfigStore.loadConfig()

app.mount('#app')
