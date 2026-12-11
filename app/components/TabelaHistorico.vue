<script setup lang="ts">
import type { Emprestimo } from '#shared/types/biblioteca'

defineProps<{ registros: Emprestimo[] }>()

function formatarData(data: string) {
  return data.split('-').reverse().join('/')
}
</script>

<template>
  <table class="tabela-acervo" role="table">
    <caption class="somente-leitura">Empréstimos encontrados</caption>
    <thead role="rowgroup">
      <tr role="row">
        <th scope="col" role="columnheader">Livro</th>
        <th scope="col" role="columnheader">Leitor</th>
        <th scope="col" role="columnheader">Retirada</th>
        <th scope="col" role="columnheader">Devolução</th>
      </tr>
    </thead>
    <tbody role="rowgroup">
      <tr v-for="registro in registros" :key="registro.id" role="row">
        <td class="livro-titulo" role="cell">
          <strong>{{ registro.tituloLivro }}</strong><span class="livro-id">ID {{ registro.livroId }}</span>
        </td>
        <td role="cell">
          <span class="rotulo-movel" aria-hidden="true">Leitor</span>
          {{ registro.leitor.nome }} <span class="livro-id">ID {{ registro.leitor.id }}</span>
        </td>
        <td role="cell">
          <span class="rotulo-movel" aria-hidden="true">Retirada</span>
          <time :datetime="registro.retirada">{{ formatarData(registro.retirada) }}</time>
        </td>
        <td role="cell">
          <span class="rotulo-movel" aria-hidden="true">Devolução</span>
          <time v-if="registro.devolucao" :datetime="registro.devolucao">{{ formatarData(registro.devolucao) }}</time>
          <span v-else class="situacao situacao-emprestado">Em aberto</span>
        </td>
      </tr>
    </tbody>
  </table>
</template>
