<template>
  <div class="fullscreen bg-app-brand text-white text-center q-pa-md flex flex-center">
    <div>
      <div class="text-h1">404</div>
      <div class="text-h6 text-app-muted q-mt-md">Страница не найдена</div>
      <q-btn
        class="q-mt-xl"
        color="white"
        text-color="primary"
        unelevated
        to="/"
        label="На главную"
        no-caps
      />
    </div>
  </div>
</template>

<script setup lang="ts">
defineOptions({
  name: 'ErrorNotFound'
});
</script>
