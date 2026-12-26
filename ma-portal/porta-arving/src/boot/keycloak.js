import {boot} from 'quasar/wrappers'
import Keycloak from 'keycloak-js'
import {resetAllStores} from 'stores/index'

let keycloakInstance = null;
let tokenRefreshPromise = null;
let refreshTimer = null;
let reauthPromise = null;
let endingSession = false;
let authChannel = null;

export const getKeycloak = () => keycloakInstance;
export const isAuthenticated = () => Boolean(keycloakInstance?.authenticated);

const stopRefreshTimer = () => {
  if (refreshTimer !== null) {
    clearInterval(refreshTimer);
    refreshTimer = null;
  }
};

// Очищаем локальное состояние сессии: токен, таймер обновления и все Pinia-сторы.
const clearLocalSession = () => {
  stopRefreshTimer();
  if (keycloakInstance) {
    keycloakInstance.onTokenExpired = null;
    keycloakInstance.onAuthLogout = null;
    keycloakInstance.onAuthRefreshError = null;
  }
  keycloakInstance?.clearToken();
  resetAllStores();
};

export const clearSession = clearLocalSession;

// Один in-flight promise на все параллельные запросы: обновление токена не должно гоняться.
export const refreshToken = (minValidity = 30) => {
  if (!keycloakInstance || !keycloakInstance.authenticated)
    return Promise.resolve(false);
  if (!tokenRefreshPromise) {
    tokenRefreshPromise = keycloakInstance.updateToken(minValidity)
      .catch(() => {
        console.error('Не удалось обновить токен Keycloak');
        handleSessionExpired();
        return false;
      })
      .finally(() => {
        tokenRefreshPromise = null;
      });
  }
  return tokenRefreshPromise;
}

// Явный выход пользователя: завершаем сессию в Keycloak и очищаем другие вкладки.
export const logout = () => {
  endingSession = true;
  const keycloak = keycloakInstance;
  clearLocalSession();
  try {
    authChannel?.postMessage({type: 'logout'});
  } catch (e) {
    console.error('Не удалось оповестить другие вкладки о выходе');
  }
  if (!keycloak)
    return Promise.resolve();
  return keycloak.logout()
    .catch(() => console.error('Не удалось завершить сессию Keycloak'));
};

// Истечение/отзыв сессии (401 от API, onAuthLogout, onAuthRefreshError):
// очищаем данные и возвращаем пользователя на вход в Keycloak.
export const handleSessionExpired = () => {
  if (endingSession)
    return Promise.resolve();
  if (reauthPromise)
    return reauthPromise;
  const keycloak = keycloakInstance;
  clearLocalSession();
  try {
    authChannel?.postMessage({type: 'logout'});
  } catch (e) {
    console.error('Не удалось оповестить другие вкладки о завершении сессии');
  }
  if (!keycloak)
    return Promise.resolve();
  reauthPromise = keycloak.login()
    .catch(() => console.error('Не удалось повторно авторизоваться'))
    .finally(() => {
      reauthPromise = null;
    });
  return reauthPromise;
};

const setupAuthChannel = () => {
  if (typeof BroadcastChannel === 'undefined')
    return;
  authChannel = new BroadcastChannel('arving-auth');
  authChannel.onmessage = (event) => {
    if (event.data?.type === 'logout') {
      endingSession = true;
      clearLocalSession();
      keycloakInstance?.login()
        .catch(() => console.error('Не удалось повторно авторизоваться'));
    }
  };
};

export default boot(({app}) => {
  return new Promise(resolve => {
    const keycloak = new Keycloak({
      url: 'http://localhost:8180/',
      realm: 'ma_account',
      clientId: 'account-key'
    })
    keycloakInstance = keycloak;
    setupAuthChannel();

    keycloak.init({
      onLoad: 'login-required',
      checkLoginIframe: false,
      enableLogging: false,
      onTokenExpired: () => {
        refreshToken(0);
      },
      onAuthLogout: () => {
        handleSessionExpired();
      },
      onAuthRefreshError: () => {
        handleSessionExpired();
      }
    }).then((authenticated) => {
      app.config.globalProperties.$keycloak = keycloak

      if (authenticated) {
        // Резервное обновление раз в минуту; основной путь — интерцептор axios.
        refreshTimer = setInterval(() => refreshToken(60), 60000)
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
