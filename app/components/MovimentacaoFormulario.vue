<script setup lang="ts">
const props = defineProps<{ tipo: 'emprestimo' | 'devolucao' }>()
const emitir = defineEmits<{ concluido: [] }>()
const emprestimo = computed(() => props.tipo === 'emprestimo')
const livroId = ref('')
const leitorId = ref('')
const sucesso = ref('')
const tituloId = useId()
const { formulario, enviando, erro, executar } = useFormulario('Não foi possível registrar a operação. Tente novamente.')

function registrar() {
  return executar(async () => {
    sucesso.value = ''
    if (emprestimo.value) {
      const registro = await $fetch('/api/emprestimos', { method: 'POST', body: { livroId: livroId.value, leitorId: leitorId.value } })
      sucesso.value = `Empréstimo registrado para ${registro.leitor.nome}.`
    } else {
      await $fetch('/api/devolucoes', { method: 'POST', body: { livroId: livroId.value } })
      sucesso.value = 'Devolução registrada com sucesso.'
    }
    livroId.value = ''
    leitorId.value = ''
    emitir('concluido')
  })
}
</script>

<template>
  <section class="painel cadastro" :aria-labelledby="tituloId">
    <h2 :id="tituloId">{{ emprestimo ? 'Registrar empréstimo' : 'Registrar devolução' }}</h2>
    <form ref="formulario" :aria-busy="enviando" @submit.prevent="registrar">
      <div class="campos-empilhados">
        <ErroFormulario :erro="erro" :campos="emprestimo ? ['livroId', 'leitorId'] : ['livroId']" />
        <CampoTexto v-model="livroId" :rotulo="emprestimo ? 'ID do livro para emprestar' : 'ID do livro para devolver'"
          :erro="erro?.campo === 'livroId' ? erro.mensagem : undefined" />
        <CampoTexto v-if="emprestimo" v-model="leitorId" rotulo="ID do leitor" numerico
          :erro="erro?.campo === 'leitorId' ? erro.mensagem : undefined" />
      </div>
      <div class="cadastro-acoes">
        <button class="botao botao-primario" type="submit" :disabled="enviando">
          {{ enviando ? 'Registrando…' : emprestimo ? 'Emprestar livro' : 'Devolver livro' }}
        </button>
      </div>
    </form>
    <p v-if="sucesso" class="aviso aviso-sucesso mensagem-operacao" role="status">{{ sucesso }}</p>
  </section>
</template>
