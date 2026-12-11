<script setup lang="ts">
import type { Livro } from '#shared/types/biblioteca'
import { LIMITE_AUTOR, LIMITE_CATEGORIA, LIMITE_TITULO } from '#shared/utils/limites'

const props = defineProps<{ livro?: Livro }>()
const dados = reactive({
  id: props.livro?.id ?? '',
  titulo: props.livro?.titulo ?? '',
  autor: props.livro?.autor ?? '',
  categoria: props.livro?.categoria ?? '',
})
const { formulario, enviando, erro, executar } = useFormulario('Não foi possível salvar o livro. Tente novamente.')
const aviso = useAvisoBiblioteca()

function salvar() {
  return executar(async () => {
    if (props.livro) {
      await $fetch('/api/livro', { method: 'PATCH', query: { id: props.livro.id }, body: dados })
    } else {
      await $fetch('/api/livros', { method: 'POST', body: dados })
    }
    aviso.value = { caminho: '/', mensagem: props.livro ? 'Livro atualizado com sucesso.' : 'Livro cadastrado com sucesso.' }
    await navigateTo('/')
  })
}
</script>

<template>
  <form ref="formulario" class="painel cadastro" :aria-busy="enviando" @submit.prevent="salvar">
    <ErroFormulario :erro="erro" :campos="['id', 'titulo', 'autor', 'categoria']" />
    <div class="cadastro-campos">
      <CampoTexto v-model="dados.id" rotulo="ID do livro" :numerico="!livro" :somente-leitura="Boolean(livro)"
        :erro="erro?.campo === 'id' ? erro.mensagem : undefined" />
      <CampoTexto v-model="dados.titulo" rotulo="Título" :limite="LIMITE_TITULO"
        :erro="erro?.campo === 'titulo' ? erro.mensagem : undefined" />
      <CampoTexto v-model="dados.autor" rotulo="Autor" :limite="LIMITE_AUTOR"
        :erro="erro?.campo === 'autor' ? erro.mensagem : undefined" />
      <CampoTexto v-model="dados.categoria" rotulo="Categoria" :limite="LIMITE_CATEGORIA"
        :erro="erro?.campo === 'categoria' ? erro.mensagem : undefined" />
    </div>
    <div class="cadastro-acoes">
      <button class="botao botao-primario" type="submit" :disabled="enviando">
        {{ enviando ? 'Salvando…' : livro ? 'Salvar alterações' : 'Cadastrar livro' }}
      </button>
      <NuxtLink class="botao botao-secundario" to="/">Cancelar</NuxtLink>
    </div>
  </form>
</template>
