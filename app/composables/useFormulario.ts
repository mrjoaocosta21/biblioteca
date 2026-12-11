import type { ErroApi } from '~/utils/erro-api'

export function useFormulario(mensagemPadrao: string) {
  const formulario = ref<HTMLFormElement | null>(null)
  const enviando = ref(false)
  const erro = ref<ErroApi | null>(null)

  async function executar(operacao: () => Promise<unknown>) {
    if (enviando.value) return
    enviando.value = true
    erro.value = null
    try {
      await operacao()
    } catch (falha) {
      erro.value = erroApi(falha, mensagemPadrao)
      await nextTick()
      const destino = formulario.value?.querySelector<HTMLElement>('[aria-invalid="true"]')
        ?? formulario.value?.querySelector<HTMLElement>('[tabindex="-1"][role="alert"]')
      destino?.focus()
    } finally {
      enviando.value = false
    }
  }

  return { formulario, enviando, erro, executar }
}
