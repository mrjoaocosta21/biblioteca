<script setup lang="ts">
import type { Livro } from '#shared/types/biblioteca'

useHead({ title: 'Editar livro' })
const route = useRoute()
const query = computed(() => ({ id: route.query.id }))
const { data: livro, error, status, refresh } = await useFetch<Livro>('/api/livro', { query })
</script>

<template>
  <section class="conteudo-formulario">
    <NuxtLink class="voltar" to="/">Voltar ao catálogo</NuxtLink>
    <div class="titulo-pagina"><h1>Editar livro</h1></div>
    <p v-if="status === 'pending'" role="status">Carregando o livro…</p>
    <div v-else-if="error" class="painel cadastro">
      <p class="aviso aviso-erro" role="alert">{{ erroApi(error, 'Não foi possível carregar o livro.').mensagem }}</p>
      <button v-if="erroApi(error, '').status === 503" class="botao botao-secundario" type="button" @click="refresh()">
        Tentar novamente
      </button>
    </div>
    <LivroFormulario v-else-if="livro" :key="livro.id" :livro="livro" />
  </section>
</template>
