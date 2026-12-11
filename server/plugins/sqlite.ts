import { fecharBiblioteca } from '../utils/api-biblioteca.ts'

export default defineNitroPlugin(nitro => {
  nitro.hooks.hook('close', fecharBiblioteca)
})
