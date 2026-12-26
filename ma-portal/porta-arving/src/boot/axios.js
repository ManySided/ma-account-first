import {boot} from 'quasar/wrappers'
import axios from 'axios'
import {getKeycloak, refreshToken} from 'boot/keycloak'

const api = axios.create({
  baseURL: 'http://localhost:8091', // 'http://back:8091',
  timeout: 30000
})

export default boot(({app}) => {
  // Единый клиент только для сторов: компоненты не должны вызывать API напрямую.
  api.interceptors.request.use(async (config) => {
    const keycloak = getKeycloak() || app.config.globalProperties.$keycloak;
    if (keycloak?.authenticated && keycloak.token && config.headers) {
      // Таймер обновления может не успеть — проверяем срок прямо перед запросом.
      if (keycloak.isTokenExpired(30))
        await refreshToken(30);
      if (keycloak.token)
        config.headers.Authorization = `Bearer ${keycloak.token}`;
    }
    return config;
  });

  api.interceptors.response.use(
    (response) => response,
    (error) => {
      // 401 означает устаревшую/отозванную сессию: очищаем токен и повторяем логин.
      if (error.response?.status === 401) {
        const keycloak = getKeycloak();
        if (keycloak) {
          keycloak.clearToken();
          keycloak.login().catch(() => console.error('Не удалось повторно авторизоваться'));
        }
      }
      return Promise.reject(error);
    }
  );
})

export {axios, api}
