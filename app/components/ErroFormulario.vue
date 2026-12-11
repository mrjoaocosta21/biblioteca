<script setup lang="ts">
import type { ErroApi } from '~/utils/erro-api'

defineProps<{ erro: ErroApi | null, campos: string[] }>()
</script>

<template>
  <p v-if="erro && (!erro.campo || !campos.includes(erro.campo))" class="aviso aviso-erro" role="alert" tabindex="-1">
    {{ erro.mensagem }}
  </p>
</template>
