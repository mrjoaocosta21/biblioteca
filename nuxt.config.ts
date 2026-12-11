export default defineNuxtConfig({
  css: ['~/assets/biblioteca.css', '~/assets/biblioteca-nuxt.css'],
  app: {
    head: {
      htmlAttrs: { lang: 'pt-BR' },
      titleTemplate: '%s | Biblioteca',
    },
  },
  runtimeConfig: {
    bibliotecaBanco: 'biblioteca.db',
  },
  nitro: { preset: 'node-server' },
  devtools: { enabled: false },
})
