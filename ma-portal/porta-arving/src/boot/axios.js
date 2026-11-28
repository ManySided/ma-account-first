import {boot} from 'quasar/wrappers'
import axios from 'axios'

const api = axios.create({
  baseURL: 'http://localhost:8091', // 'http://back:8091',
  timeout: 30000
})

export default boot(({app}) => {
  // Единый клиент только для сторов: компоненты не должны вызывать API напрямую.
  api.interceptors.request.use((config) => {
    const keycloak = app.config.globalProperties.$keycloak;
    if (keycloak?.authenticated && keycloak.token && config.headers) {
      config.headers.Authorization = `Bearer ${keycloak.token}`;
    }
    return config;
  });
})

export {axios, api}
