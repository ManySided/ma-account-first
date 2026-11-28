import {boot} from 'quasar/wrappers'
import Keycloak from 'keycloak-js'

export default boot(({app}) => {
  return new Promise(resolve => {
    const keycloak = new Keycloak({
      url: 'http://localhost:8180/',
      realm: 'ma_account',
      clientId: 'account-key'
    })

    keycloak.init({
      onLoad: 'login-required',
      checkLoginIframe: false,
      enableLogging: false
    }).then((authenticated) => {
      app.config.globalProperties.$keycloak = keycloak

      if (authenticated) {
        // Токен обновляется за минуту до истечения; проверять раз в минуту, а не каждые 6 секунд.
        setInterval(() => {
          keycloak.updateToken(60).catch(() => {
            console.error('Не удалось обновить токен Keycloak')
          })
        }, 60000)
      } else {
        console.error('Пользователь не авторизован в Keycloak')
      }
      // Boot-файл должен завершиться в любой ветке, иначе приложение останется пустым.
      resolve()
    }).catch((error) => {
      console.error('Ошибка авторизации в Keycloak', error)
      app.config.globalProperties.$keycloak = keycloak
      resolve()
    })
  })
})
