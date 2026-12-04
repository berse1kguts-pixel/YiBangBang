import { createApp } from 'vue'
import ArcoVue from '@arco-design/web-vue'
import '@arco-design/web-vue/dist/arco.css'
import App from './App.vue'
import router from './router'
import TablePagination from './components/TablePagination.vue'

const app = createApp(App)
app.use(ArcoVue)
app.use(router)
app.component('TablePagination', TablePagination)
app.mount('#app')
