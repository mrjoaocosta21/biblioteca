<script setup lang="ts">
defineProps<{ emprestado: boolean }>()
</script>

<template>
  <span class="situacao" :class="emprestado ? 'situacao-emprestado' : 'situacao-disponivel'">
    {{ emprestado ? 'Emprestado' : 'Disponível' }}
  </span>
</template>
