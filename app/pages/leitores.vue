<script setup lang="ts">
import type { Leitor } from '#shared/types/biblioteca'
import { LIMITE_NOME } from '#shared/utils/limites'

useHead({ title: 'Leitores' })
const novoLeitor = reactive({ id: '', nome: '' })
const cadastrado = ref<Leitor | null>(null)
const cadastro = useFormulario('Não foi possível cadastrar o leitor. Tente novamente.')
const { formulario: formularioCadastro } = cadastro

const idBusca = ref('')
const leitor = ref<Leitor | null>(null)
const consulta = useFormulario('Não foi possível consultar o leitor. Tente novamente.')
const { formulario: formularioBusca } = consulta

function cadastrar() {
  return cadastro.executar(async () => {
    cadastrado.value = null
    cadastrado.value = await $fetch<Leitor>('/api/leitores', { method: 'POST', body: novoLeitor })
    Object.assign(novoLeitor, { id: '', nome: '' })
  })
}

function buscar() {
  return consulta.executar(async () => {
    leitor.value = null
    leitor.value = await $fetch<Leitor>('/api/leitores', { query: { id: idBusca.value } })
  })
}
</script>

<template>
  <div class="titulo-pagina"><h1>Leitores</h1></div>
  <div class="grade-paineis">
    <section class="painel cadastro" aria-labelledby="titulo-cadastro-leitor">
      <h2 id="titulo-cadastro-leitor">Cadastrar leitor</h2>
      <form ref="formularioCadastro" :aria-busy="cadastro.enviando.value" @submit.prevent="cadastrar">
        <div class="campos-empilhados">
          <ErroFormulario :erro="cadastro.erro.value" :campos="['id', 'nome']" />
          <CampoTexto v-model="novoLeitor.id" rotulo="ID do novo leitor" numerico
            :erro="cadastro.erro.value?.campo === 'id' ? cadastro.erro.value.mensagem : undefined" />
          <CampoTexto v-model="novoLeitor.nome" rotulo="Nome" :limite="LIMITE_NOME"
            :erro="cadastro.erro.value?.campo === 'nome' ? cadastro.erro.value.mensagem : undefined" />
        </div>
        <div class="cadastro-acoes">
          <button class="botao botao-primario" type="submit" :disabled="cadastro.enviando.value">
            {{ cadastro.enviando.value ? 'Cadastrando…' : 'Cadastrar leitor' }}
          </button>
        </div>
      </form>
      <div v-if="cadastrado" class="aviso aviso-sucesso mensagem-operacao" role="status">
        {{ cadastrado.nome }}, ID {{ cadastrado.id }}, cadastrado com sucesso.
      </div>
    </section>

    <section class="painel cadastro" aria-labelledby="titulo-consulta-leitor">
      <h2 id="titulo-consulta-leitor">Consultar leitor</h2>
      <form ref="formularioBusca" :aria-busy="consulta.enviando.value" @submit.prevent="buscar">
        <div class="campos-empilhados">
          <ErroFormulario :erro="consulta.erro.value" :campos="['id']" />
          <CampoTexto v-model="idBusca" rotulo="ID do leitor" numerico
            :erro="consulta.erro.value?.campo === 'id' ? consulta.erro.value.mensagem : undefined" />
        </div>
        <div class="cadastro-acoes">
          <button class="botao botao-secundario" type="submit" :disabled="consulta.enviando.value">
            {{ consulta.enviando.value ? 'Buscando…' : 'Buscar leitor' }}
          </button>
        </div>
      </form>
      <div v-if="leitor" class="campos-empilhados">
        <p role="status"><strong>{{ leitor.nome }}</strong> <span class="livro-id">ID {{ leitor.id }}</span></p>
        <NuxtLink :to="{ path: '/circulacao', query: { tipo: 'leitor', id: leitor.id }, hash: '#historico' }">
          Ver histórico de empréstimos
        </NuxtLink>
      </div>
    </section>
  </div>
</template>
