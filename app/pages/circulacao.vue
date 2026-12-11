<script setup lang="ts">
import type { Emprestimo } from '#shared/types/biblioteca'

useHead({ title: 'Circulação' })
const route = useRoute()
const tipo = computed(() => route.query.tipo === 'leitor' ? 'leitor' : 'livro')
const id = computed(() => typeof route.query.id === 'string' ? route.query.id : '')
const tipoBusca = ref(tipo.value)
const idBusca = ref(id.value)
watch([tipo, id], ([novoTipo, novoId]) => {
  tipoBusca.value = novoTipo
  idBusca.value = novoId
})

const requisitar = useRequestFetch()
const { data: registros, error, status, refresh } = await useAsyncData(() => `historico:${tipo.value}:${id.value}`, () => {
  if (!id.value) return Promise.resolve([])
  const query = tipo.value === 'leitor' ? { leitorId: id.value } : { livroId: id.value }
  return requisitar<Emprestimo[]>('/api/emprestimos', { query })
}, { default: () => [] as Emprestimo[] })

function buscar() {
  if (idBusca.value === id.value && tipoBusca.value === tipo.value) return refresh()
  return navigateTo({ path: '/circulacao', query: { tipo: tipoBusca.value, id: idBusca.value }, hash: '#historico' })
}
</script>

<template>
  <div class="titulo-pagina"><h1>Circulação</h1></div>
  <div class="grade-paineis">
    <MovimentacaoFormulario tipo="emprestimo" @concluido="refresh()" />
    <MovimentacaoFormulario tipo="devolucao" @concluido="refresh()" />
  </div>

  <section id="historico" class="painel cadastro painel-historico" aria-labelledby="titulo-historico">
    <h2 id="titulo-historico">Histórico de empréstimos</h2>
    <form class="campos-empilhados filtros-historico" role="search" aria-label="Histórico de empréstimos" @submit.prevent="buscar">
      <div>
        <label for="tipo-historico">Consultar por</label>
        <select id="tipo-historico" v-model="tipoBusca">
          <option value="livro">Livro</option>
          <option value="leitor">Leitor</option>
        </select>
      </div>
      <CampoTexto v-model="idBusca" :rotulo="tipoBusca === 'livro' ? 'ID do livro' : 'ID do leitor'" :numerico="tipoBusca === 'leitor'" />
      <button class="botao botao-secundario" type="submit" :disabled="status === 'pending'">Consultar histórico</button>
      <NuxtLink v-if="id" class="link-limpar" to="/circulacao#historico">Limpar consulta</NuxtLink>
    </form>
    <div v-if="id" class="campos-empilhados" :aria-busy="status === 'pending'">
      <p v-if="status === 'pending'" role="status">Carregando o histórico…</p>
      <p v-else-if="error" class="aviso aviso-erro" role="alert">
        {{ erroApi(error, 'Não foi possível consultar o histórico. Tente novamente.').mensagem }}
      </p>
      <p v-else-if="!registros.length" role="status">Nenhum empréstimo encontrado.</p>
      <TabelaHistorico v-else :registros="registros" />
    </div>
  </section>
</template>
