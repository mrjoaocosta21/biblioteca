<script setup lang="ts">
import type { Livro } from '#shared/types/biblioteca'

useHead({ title: 'Catálogo' })
const route = useRoute()
const consulta = computed(() => typeof route.query.id === 'string' ? route.query.id : '')
const busca = ref(consulta.value)
watch(consulta, id => { busca.value = id })
const requisitar = useRequestFetch()

const { data: livros, error, status, refresh } = await useAsyncData(() => `catalogo:${consulta.value}`, async () => {
  if (!consulta.value) return requisitar<Livro[]>('/api/livros')
  try {
    return [await requisitar<Livro>('/api/livro', { query: { id: consulta.value } })]
  } catch (erro) {
    if (erroApi(erro, '').status === 404) return []
    throw erro
  }
}, { default: () => [] as Livro[] })

function buscar() {
  if (busca.value === consulta.value) return refresh()
  return navigateTo({ path: '/', query: busca.value.trim() ? { id: busca.value } : {} })
}
</script>

<template>
  <div class="titulo-pagina">
    <h1>Catálogo de livros</h1>
    <NuxtLink class="botao botao-primario" to="/livros/novo">Cadastrar livro</NuxtLink>
  </div>
  <section class="painel" aria-labelledby="titulo-acervo">
    <div class="painel-controles">
      <div>
        <h2 id="titulo-acervo">{{ consulta ? 'Resultado da busca' : 'Acervo' }}</h2>
        <p v-if="status === 'success'" class="total" aria-live="polite">
          {{ livros.length }} {{ livros.length === 1 ? 'livro' : 'livros' }}
        </p>
      </div>
      <form class="busca" role="search" @submit.prevent="buscar">
        <label for="busca-livro">Buscar livro pelo ID</label>
        <div class="busca-acoes">
          <input id="busca-livro" v-model="busca" name="id" type="text">
          <button class="botao botao-secundario" type="submit">Buscar</button>
          <NuxtLink v-if="consulta" class="link-limpar" to="/">Limpar busca</NuxtLink>
        </div>
      </form>
    </div>
    <div :aria-busy="status === 'pending'">
      <p v-if="status === 'pending'" class="painel-estado" role="status">Carregando o catálogo…</p>
      <div v-else-if="error" class="painel-estado">
        <p role="alert">{{ erroApi(error, 'Não foi possível consultar o catálogo.').mensagem }}</p>
        <button class="botao botao-secundario" type="button" @click="refresh()">Tentar novamente</button>
      </div>
      <p v-else-if="!livros.length" class="painel-estado">
        {{ consulta ? 'Nenhum livro encontrado com esse ID.' : 'Nenhum livro cadastrado.' }}
      </p>
      <table v-else class="tabela-acervo" role="table">
        <caption class="somente-leitura">Livros do acervo</caption>
        <thead role="rowgroup">
          <tr role="row">
            <th scope="col" role="columnheader">Livro</th>
            <th scope="col" role="columnheader">Autor</th>
            <th scope="col" role="columnheader">Categoria</th>
            <th scope="col" role="columnheader">Situação</th>
            <th scope="col" role="columnheader">Ações</th>
          </tr>
        </thead>
        <tbody role="rowgroup">
          <tr v-for="livro in livros" :key="livro.id" role="row">
            <td class="livro-titulo" role="cell"><strong>{{ livro.titulo }}</strong><span class="livro-id">ID {{ livro.id }}</span></td>
            <td role="cell"><span class="rotulo-movel" aria-hidden="true">Autor</span>{{ livro.autor }}</td>
            <td role="cell"><span class="rotulo-movel" aria-hidden="true">Categoria</span>{{ livro.categoria }}</td>
            <td class="livro-situacao" role="cell"><SituacaoLivro :emprestado="livro.emprestado" /></td>
            <td class="livro-acoes" role="cell">
              <div>
                <NuxtLink class="acao-livro" :to="{ path: '/livros/editar', query: { id: livro.id } }"
                  :aria-label="`Editar ${livro.titulo}, ID ${livro.id}`">Editar</NuxtLink>
                <NuxtLink class="acao-livro" :to="{ path: '/circulacao', query: { tipo: 'livro', id: livro.id }, hash: '#historico' }"
                  :aria-label="`Histórico de ${livro.titulo}, ID ${livro.id}`">Histórico</NuxtLink>
                <NuxtLink v-if="!livro.emprestado" class="acao-livro acao-excluir"
                  :to="{ path: '/livros/excluir', query: { id: livro.id } }"
                  :aria-label="`Excluir ${livro.titulo}, ID ${livro.id}`">Excluir</NuxtLink>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </section>
</template>
