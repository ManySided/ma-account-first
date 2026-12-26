import { store } from 'quasar/wrappers'
import { createPinia, Store } from 'pinia'
import { Router } from 'vue-router';

// Список созданных сторов нужен для полной очистки состояния при выходе из сессии.
const createdStores = new Set<Store>();

/*
 * When adding new properties to stores, you should also
 * extend the `PiniaCustomProperties` interface.
 * @see https://pinia.vuejs.org/core-concepts/plugins.html#typing-new-store-properties
 */
declare module 'pinia' {
  export interface PiniaCustomProperties {
    readonly router: Router;
  }
}

/*
 * If not building with SSR mode, you can
 * directly export the Store instantiation;
 *
 * The function below can be async too; either use
 * async/await or return a Promise which resolves
 * with the Store instance.
 */

export default store((/* { ssrContext } */) => {
  const pinia = createPinia()

  pinia.use(({store: currentStore}) => {
    createdStores.add(currentStore)
  })

  return pinia
})

// При выходе или истечении сессии данные предыдущего пользователя не должны оставаться в памяти.
export function resetAllStores(): void {
  createdStores.forEach((currentStore) => currentStore.$reset())
}
