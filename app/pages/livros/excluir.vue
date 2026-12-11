<script setup lang="ts">
import type { Livro } from '#shared/types/biblioteca'

useHead({ title: 'Excluir livro' })
const route = useRoute()
const query = computed(() => ({ id: route.query.id }))
const { data: livro, error, status, refresh } = await useFetch<Livro>('/api/livro', { query })
const { formulario, enviando, erro, executar } = useFormulario('Não foi possível excluir o livro. Tente novamente.')
const aviso = useAvisoBiblioteca()

function excluir() {
  const confirmado = livro.value
  if (!confirmado || confirmado.emprestado) return
  return executar(async () => {
    try {
      await $fetch('/api/livro', { method: 'DELETE', query: { id: confirmado.id }, body: { titulo: confirmado.titulo } })
    } catch (falha) {
      if (erroApi(falha, '').status === 409) await refresh()
      throw falha
    }
    aviso.value = { caminho: '/', mensagem: 'Livro excluído com sucesso.' }
    await navigateTo('/')
  })
}
</script>

<template>
  <section class="conteudo-formulario">
    <NuxtLink class="voltar" to="/">Voltar ao catálogo</NuxtLink>
    <div class="titulo-pagina"><h1>Excluir livro</h1></div>
    <p v-if="status === 'pending'" role="status">Carregando o livro…</p>
    <div v-else-if="error" class="painel cadastro">
      <p class="aviso aviso-erro" role="alert">{{ erroApi(error, 'Não foi possível carregar o livro.').mensagem }}</p>
      <button v-if="erroApi(error, '').status === 503" class="botao botao-secundario" type="button" @click="refresh()">
        Tentar novamente
      </button>
    </div>
    <form v-else-if="livro" ref="formulario" class="painel cadastro formulario-exclusao" :aria-busy="enviando" @submit.prevent="excluir">
      <h2>{{ livro.titulo }}</h2>
      <dl class="detalhes-livro">
        <div><dt>ID do livro</dt><dd>{{ livro.id }}</dd></div>
        <div><dt>Autor</dt><dd>{{ livro.autor }}</dd></div>
        <div><dt>Categoria</dt><dd>{{ livro.categoria }}</dd></div>
      </dl>
      <ErroFormulario :erro="erro" :campos="[]" />
      <p v-if="livro.emprestado">Devolva o livro antes de excluí-lo.</p>
      <p v-else>Confirme a remoção deste livro do catálogo.</p>
      <div class="cadastro-acoes">
        <button v-if="!livro.emprestado" class="botao botao-perigo" type="submit" :disabled="enviando">
          {{ enviando ? 'Excluindo…' : 'Confirmar exclusão' }}
        </button>
        <NuxtLink class="botao botao-secundario" to="/">Cancelar</NuxtLink>
      </div>
    </form>
  </section>
</template>
