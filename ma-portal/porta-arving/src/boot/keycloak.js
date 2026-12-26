import {boot} from 'quasar/wrappers'
import Keycloak from 'keycloak-js'

let keycloakInstance = null;
let tokenRefreshPromise = null;

export const getKeycloak = () => keycloakInstance;
export const isAuthenticated = () => Boolean(keycloakInstance?.authenticated);

// Один in-flight promise на все параллельные запросы: обновление токена не должно гоняться.
export const refreshToken = (minValidity = 30) => {
  if (!keycloakInstance || !keycloakInstance.authenticated)
    return Promise.resolve(false);
  if (!tokenRefreshPromise) {
    tokenRefreshPromise = keycloakInstance.updateToken(minValidity)
      .catch(() => {
        console.error('Не удалось обновить токен Keycloak');
        return false;
      })
      .finally(() => {
        tokenRefreshPromise = null;
      });
  }
  return tokenRefreshPromise;
}

export default boot(({app}) => {
  return new Promise(resolve => {
    const keycloak = new Keycloak({
      url: 'http://localhost:8180/',
      realm: 'ma_account',
      clientId: 'account-key'
    })
    keycloakInstance = keycloak;

    keycloak.init({
      onLoad: 'login-required',
      checkLoginIframe: false,
      enableLogging: false
    }).then((authenticated) => {
      app.config.globalProperties.$keycloak = keycloak

      if (authenticated) {
        // Резервное обновление раз в минуту; основной путь — интерцептор axios.
        setInterval(() => refreshToken(60), 60000)
      } else {
        console.error('Пользователь не авторизован в Keycloak')
      }
      // Boot-файл должен завершиться в любой ветке, иначе приложение останется пустым.
      resolve()
    }).catch((error) => {
      // Не логируем объект ошибки целиком: он может содержать URL с code/state.
      console.error('Ошибка авторизации в Keycloak', error?.error || error?.error_description || 'неизвестная ошибка')
      app.config.globalProperties.$keycloak = keycloak
      resolve()
    })
  })
})
